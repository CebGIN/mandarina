package mandarina.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EngineLoopTest {

    @BeforeEach
    void clearRecorder() {
        Recorder.clear();
    }

    @Test
    void fixedStepRunsExactStepsAndDt() {
        FixedA module = new FixedA();
        Engine engine = engine(0.1);
        engine.install(module);

        FrameReport first = engine.tick(0.25);
        assertEquals(2, first.steps());
        assertEquals(List.of(0.1, 0.1), module.dts);

        assertEquals(1, engine.tick(0.05).steps());
        assertEquals(0, engine.tick(0.05).steps());
        assertEquals(3, module.dts.size());
        assertTrue(module.dts.stream().allMatch(dt -> Math.abs(dt - 0.1) < 1e-9));
    }

    @Test
    void freeStepRunsOncePerFrameWithRealDelta() {
        FreeA free = new FreeA();
        Engine engine = engine(0.1);
        engine.install(free);

        engine.tick(0.25);
        engine.tick(0.1);

        assertEquals(List.of(0.25, 0.1), free.dts);
    }

    @Test
    void priorityOrderIsStrictBetweenTiers() {
        Engine engine = engine(0.1);
        engine.install(new FixedA());
        engine.install(new FixedB());

        engine.tick(0.1);

        assertEquals(List.of("start:A", "start:B", "update:A", "update:B"), Recorder.events());
    }

    @Test
    void samePriorityTierRunsInParallel() {
        TierA a = new TierA();
        TierB b = new TierB();
        CyclicBarrier barrier = new CyclicBarrier(2);
        a.barrier = barrier;
        b.barrier = barrier;

        Engine engine = engine(0.1);
        engine.install(a);
        engine.install(b);
        engine.tick(0.1);

        assertFalse(a.timedOut, "TierA agotó el tiempo: el tier no se ejecutó en paralelo");
        assertFalse(b.timedOut, "TierB agotó el tiempo: el tier no se ejecutó en paralelo");
        assertEquals(2, a.threads.size() + b.threads.size());
        assertFalse(a.threads.contains(Thread.currentThread().threadId()),
                "un tier con dos módulos no debería ejecutarse en el hilo del bucle");
    }

    @Test
    void singleModuleTierRunsOnLoopThread() {
        FixedA module = new FixedA();
        Engine engine = engine(0.1);
        engine.install(module);

        engine.tick(0.1);

        assertEquals(Set.of(Thread.currentThread().threadId()), module.threads);
    }

    @Test
    void mixedCadenceAtSamePriorityIsRejected() {
        Engine engine = engine(0.1);
        engine.install(new FixedA());

        assertThrows(ConfigurationException.class, () -> engine.install(new FreeAtPriority10()));
    }

    @Test
    void pauseStopsSimulationButNotFreeModules() {
        FixedA fixed = new FixedA();
        FreeA free = new FreeA();
        Engine engine = engine(0.1);
        engine.install(fixed);
        engine.install(free);

        engine.pause();
        FrameReport paused = engine.tick(1.0);
        assertEquals(0, paused.steps());
        assertEquals(0, fixed.dts.size());
        assertEquals(1, free.dts.size());

        engine.stepOnce();
        FrameReport stepped = engine.tick(0.0);
        assertEquals(1, stepped.steps());
        assertEquals(1, fixed.dts.size());
        assertEquals(2, free.dts.size());
    }

    @Test
    void timeScaleScalesSimulationTime() {
        FixedA module = new FixedA();
        Engine engine = engine(0.1);
        engine.install(module);
        engine.timeScale(0.5);

        assertEquals(2, engine.tick(0.4).steps());
        assertEquals(2, module.dts.size());
    }

    @Test
    void maxCatchUpDropsSurplusAndWarnsOnce() {
        FixedA module = new FixedA();
        Engine engine = new Engine(EngineConfig.builder().fixedStep(0.1).maxCatchUpSteps(2).build());
        engine.install(module);

        FrameReport report = engine.tick(1.0);
        assertEquals(2, report.steps());
        assertEquals(2, module.dts.size());
        assertEquals(0.0, report.alpha(), 1e-9);

        assertEquals(1, engine.tick(0.1).steps());
        assertEquals(3, module.dts.size());
    }

    @Test
    void alphaCarriesTheRemainder() {
        Engine engine = engine(0.1);
        engine.install(new FixedA());

        assertEquals(0.5, engine.tick(0.25).alpha(), 1e-9);
    }

    @Test
    void lifecycleIsStartAscendingAndStopDescending() {
        Engine engine = engine(0.1);
        engine.install(new FixedB());
        engine.install(new FixedA());

        engine.start();
        engine.stop();

        assertEquals(List.of("start:A", "start:B", "stop:B", "stop:A"), Recorder.events());
    }

    @Test
    void hotAddAndRemoveApplyAtFrameBoundary() {
        Engine engine = engine(0.1);
        engine.install(new FixedA());
        engine.tick(0.1);
        Recorder.clear();

        FixedB b = new FixedB();
        engine.add(b);
        assertEquals(List.of(), Recorder.events(), "el alta no debe ocurrir en medio de un frame");

        engine.tick(0.1);
        assertEquals(List.of("start:B", "update:A", "update:B"), Recorder.events());

        Recorder.clear();
        assertTrue(engine.remove("b"));
        engine.tick(0.1);
        assertEquals(List.of("stop:B", "update:A"), Recorder.events());
        assertFalse(engine.hasModule("b"));
    }

    @Test
    void failingModuleIsDisabledButOthersKeepRunning() {
        FixedA failing = new FixedA();
        failing.fail = true;
        FixedB healthy = new FixedB();
        Engine engine = engine(0.1);
        engine.install(failing);
        engine.install(healthy);

        engine.tick(0.1);
        engine.tick(0.1);

        assertEquals(1, failing.dts.size(), "el módulo que falla solo debe intentarlo una vez");
        assertEquals(2, healthy.dts.size());
        long failures = engine.metrics().snapshot().modules().stream()
                .filter(sample -> sample.id().equals("a"))
                .findFirst().orElseThrow().failures();
        assertEquals(1, failures);

        engine.stop();
        assertTrue(Recorder.events().contains("stop:A"));
    }

    @Test
    void duplicateIdIsRejected() {
        Engine engine = engine(0.1);
        engine.install(new FixedA());
        assertThrows(ConfigurationException.class, () -> engine.install(new FixedA()));
    }

    @Test
    void configurationCanDisableAndReorderModules() {
        EngineConfig config = EngineConfig.builder()
                .fixedStep(0.1)
                .disable("a")
                .priority("b", 5)
                .build();
        Engine engine = new Engine(config);
        engine.install(new FixedA());
        engine.install(new FixedB());

        List<ModuleInfo> modules = engine.listModules();
        assertEquals(1, modules.size());
        assertEquals("b", modules.get(0).id());
        assertEquals(5, modules.get(0).priority());
    }

    @Test
    void unknownConfiguredIdFailsAtStart() {
        EngineConfig config = EngineConfig.builder().disable("nope").build();
        Engine engine = new Engine(config);

        assertThrows(ConfigurationException.class, engine::start);
    }

    @Test
    void metricsCountCallsFramesAndSteps() {
        Engine engine = engine(0.1);
        engine.install(new FixedA());

        engine.tick(0.2);

        Metrics.Snapshot snapshot = engine.metrics().snapshot();
        assertEquals(1, snapshot.frames());
        assertEquals(2, snapshot.lastSteps());
        assertEquals(2, snapshot.modules().get(0).calls());
        assertEquals(0, snapshot.modules().get(0).failures());
    }

    private static Engine engine(double fixedStep) {
        return new Engine(EngineConfig.builder().fixedStep(fixedStep).build());
    }

    // ------------------------------------------------------------------
    // Fixtures
    // ------------------------------------------------------------------

    static class FixedBase implements FixedStep {
        final String name;
        final List<Double> dts = new ArrayList<>();
        final Set<Long> threads = ConcurrentHashMap.newKeySet();
        CyclicBarrier barrier;
        boolean fail;
        boolean timedOut;

        FixedBase(String name) {
            this.name = name;
        }

        @Override
        public void onStart(EngineServices services) {
            Recorder.add("start:" + name);
        }

        @Override
        public void onFixedStep(StepContext step) {
            dts.add(step.deltaSeconds());
            threads.add(Thread.currentThread().threadId());
            Recorder.add("update:" + name);
            if (barrier != null) {
                try {
                    barrier.await(2, TimeUnit.SECONDS);
                } catch (TimeoutException e) {
                    timedOut = true;
                    throw new IllegalStateException("El tier no se ejecutó en paralelo", e);
                } catch (Exception e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(e);
                }
            }
            if (fail) {
                throw new IllegalStateException("fallo de prueba");
            }
        }

        @Override
        public void onStop() {
            Recorder.add("stop:" + name);
        }
    }

    static class FreeBase implements FreeStep {
        final String name;
        final List<Double> dts = new ArrayList<>();

        FreeBase(String name) {
            this.name = name;
        }

        @Override
        public void onStart(EngineServices services) {
            Recorder.add("start:" + name);
        }

        @Override
        public void onFrame(FrameContext frame) {
            dts.add(frame.frameDeltaSeconds());
            Recorder.add("update:" + name);
        }

        @Override
        public void onStop() {
            Recorder.add("stop:" + name);
        }
    }

    @EngineModule(id = "a", priority = 10, autoInstall = false)
    static final class FixedA extends FixedBase {
        FixedA() {
            super("A");
        }
    }

    @EngineModule(id = "b", priority = 20, autoInstall = false)
    static final class FixedB extends FixedBase {
        FixedB() {
            super("B");
        }
    }

    @EngineModule(id = "free", priority = 30, autoInstall = false)
    static final class FreeA extends FreeBase {
        FreeA() {
            super("FREE");
        }
    }

    @EngineModule(id = "free10", priority = 10, autoInstall = false)
    static final class FreeAtPriority10 extends FreeBase {
        FreeAtPriority10() {
            super("FREE10");
        }
    }

    @EngineModule(id = "tierA", priority = 50, autoInstall = false)
    static final class TierA extends FixedBase {
        TierA() {
            super("TIER_A");
        }
    }

    @EngineModule(id = "tierB", priority = 50, autoInstall = false)
    static final class TierB extends FixedBase {
        TierB() {
            super("TIER_B");
        }
    }
}
