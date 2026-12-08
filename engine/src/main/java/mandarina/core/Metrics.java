package mandarina.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Métricas del bucle: tiempos por módulo, frames, pasos y alpha.
 *
 * <p>La medición es opcional ({@link EngineConfig#metricsEnabled()}). Aun
 * desactivada se cuentan llamadas y fallos, porque son datos baratos y útiles;
 * lo que se evita es leer el reloj en cada actualización.
 *
 * <p>Las instantáneas son inmutables y se pueden pedir desde cualquier hilo.
 * El render las usa para el overlay y la demo para el log periódico.
 */
public final class Metrics {

    private final boolean timingEnabled;
    private final Map<String, ModuleMetrics> modules = new ConcurrentHashMap<>();
    private final AtomicLong frames = new AtomicLong();
    private final AtomicLong totalSteps = new AtomicLong();

    private volatile double lastFrameMillis;
    private volatile double lastFps;
    private volatile double lastAlpha;
    private volatile int lastSteps;
    private volatile boolean paused;

    Metrics(boolean timingEnabled) {
        this.timingEnabled = timingEnabled;
    }

    void register(String id) {
        modules.computeIfAbsent(id, ignored -> new ModuleMetrics());
    }

    void unregister(String id) {
        modules.remove(id);
    }

    /** Marca el inicio de una actualización; se pasa a {@link #record}. */
    long timer() {
        return timingEnabled ? System.nanoTime() : 0L;
    }

    void record(String id, long startNanos, boolean failed) {
        ModuleMetrics metrics = modules.computeIfAbsent(id, ignored -> new ModuleMetrics());
        metrics.calls.incrementAndGet();
        if (failed) {
            metrics.failures.incrementAndGet();
        }
        if (timingEnabled && startNanos != 0L) {
            long elapsed = Math.max(0L, System.nanoTime() - startNanos);
            metrics.lastNanos.set(elapsed);
            metrics.totalNanos.addAndGet(elapsed);
            metrics.maxNanos.accumulateAndGet(elapsed, Math::max);
        }
    }

    void frame(double frameDeltaSeconds, int steps, double alpha, boolean paused) {
        frames.incrementAndGet();
        totalSteps.addAndGet(steps);
        lastFrameMillis = frameDeltaSeconds * 1000.0;
        lastFps = frameDeltaSeconds > 0 ? 1.0 / frameDeltaSeconds : 0.0;
        lastAlpha = alpha;
        lastSteps = steps;
        this.paused = paused;
    }

    /** Copia consistente de todo lo medido hasta ahora.
     *
     * @return la instantánea
     */
    public Snapshot snapshot() {
        List<ModuleSample> samples = new ArrayList<>(modules.size());
        modules.forEach((id, m) -> samples.add(m.sample(id)));
        samples.sort(Comparator.comparing(ModuleSample::id));

        return new Snapshot(
                frames.get(),
                totalSteps.get(),
                lastFrameMillis,
                lastFps,
                lastAlpha,
                lastSteps,
                paused,
                List.copyOf(samples)
        );
    }

    /** @return si se miden tiempos por módulo */
    public boolean timingEnabled() {
        return timingEnabled;
    }

    /** Datos de un módulo.
     *
     * @param id            id del módulo
     * @param calls         actualizaciones intentadas
     * @param failures      actualizaciones que lanzaron una excepción
     * @param lastMillis    duración de la última actualización, en ms
     * @param averageMillis media desde el arranque, en ms
     * @param maxMillis     máximo observado, en ms
     */
    public record ModuleSample(String id, long calls, long failures,
                               double lastMillis, double averageMillis, double maxMillis) {
    }

    /** Instantánea completa del motor.
     *
     * @param frames          frames ejecutados desde el arranque
     * @param totalSteps      pasos de simulación acumulados
     * @param lastFrameMillis duración del último frame, en ms
     * @param fps             FPS estimados con el último delta
     * @param alpha           fracción acumulada del siguiente paso
     * @param lastSteps       pasos ejecutados en el último frame
     * @param paused          si la simulación está en pausa
     * @param modules         muestra por módulo, ordenada por id
     */
    public record Snapshot(long frames, long totalSteps, double lastFrameMillis, double fps,
                           double alpha, int lastSteps, boolean paused, List<ModuleSample> modules) {
    }

    private static final class ModuleMetrics {
        private final AtomicLong calls = new AtomicLong();
        private final AtomicLong failures = new AtomicLong();
        private final AtomicLong totalNanos = new AtomicLong();
        private final AtomicLong maxNanos = new AtomicLong();
        private final AtomicLong lastNanos = new AtomicLong();

        private ModuleSample sample(String id) {
            long callCount = calls.get();
            double average = callCount == 0 ? 0.0 : totalNanos.get() / 1_000_000.0 / callCount;
            return new ModuleSample(
                    id,
                    callCount,
                    failures.get(),
                    lastNanos.get() / 1_000_000.0,
                    average,
                    maxNanos.get() / 1_000_000.0
            );
        }
    }
}
