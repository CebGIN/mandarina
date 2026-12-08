package mandarina.core;

import mandarina.ecs.EntitySystem;
import mandarina.ecs.World;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.concurrent.locks.ReentrantLock;

/**
 * El bucle. Ordena módulos por prioridad, los ejecuta según su cadencia y
 * ofrece pausa, escala de tiempo, paso manual, métricas y altas/bajas en
 * caliente.
 *
 * <h2>Reglas</h2>
 * <ul>
 *   <li>Una sola lista, ordenada por prioridad ascendente.</li>
 *   <li>Prioridades distintas: orden estricto.</li>
 *   <li>Misma prioridad: elegible para ejecutarse en paralelo, siempre que
 *       todas las piezas del tier compartan cadencia (el motor lo valida).</li>
 *   <li>Un tier con una sola pieza se ejecuta en el hilo del bucle. Eso deja
 *       OpenGL en su hilo sin casos especiales: el render va solo en su tier.</li>
 *   <li>La simulación avanza en pasos fijos; el render corre una vez por frame.</li>
 * </ul>
 *
 * <p>El motor no descubre clases: recibe instancias con {@link #install(Module)}
 * o {@link #add(Module)}. El registro generado por el procesador de
 * anotaciones instala las piezas automáticas con {@code new} directo.
 */
public final class Engine implements EngineControl {

    private static final double EPSILON = 1e-9;
    private static final long IDLE_PARK_NANOS = 1_000_000L;
    private static final AtomicInteger WORKER_NUMBER = new AtomicInteger();

    private final EngineConfig config;
    private final EngineServices services = new EngineServices();
    private final World world = new World();
    private final Metrics metrics;
    private final ExecutorService workers;
    private final ReentrantLock frameLock = new ReentrantLock();

    private final List<RegisteredModule> modules = new ArrayList<>();
    private final Map<String, RegisteredModule> byId = new LinkedHashMap<>();
    private final Set<String> knownIds = new HashSet<>();
    private final Set<String> pendingAddIds = ConcurrentHashMap.newKeySet();
    private final Queue<PendingOp> pendingOps = new ConcurrentLinkedQueue<>();

    private volatile List<Tier> tiers = List.of();
    private final AtomicBoolean shutdownRequested = new AtomicBoolean();
    private volatile boolean started;
    private volatile boolean stopped;
    private volatile boolean paused;
    private volatile double timeScale;

    private double accumulator;
    private long frameIndex;
    private double elapsedSeconds;
    private boolean stepRequested;
    private boolean timeDropWarned;

    /**
     * Crea un motor con la configuración dada.
     *
     * @param config configuración validada
     */
    public Engine(EngineConfig config) {
        this.config = Objects.requireNonNull(config, "config");
        this.metrics = new Metrics(config.metricsEnabled());
        this.timeScale = config.initialTimeScale();
        this.paused = config.startPaused();
        this.workers = Executors.newFixedThreadPool(
                Math.max(2, Runtime.getRuntime().availableProcessors()),
                runnable -> {
                    Thread thread = new Thread(runnable, "mandarina-worker-" + WORKER_NUMBER.incrementAndGet());
                    thread.setDaemon(true);
                    return thread;
                });

        // Servicios que el motor posee. El resto los registra la aplicación.
        services.register(EngineControl.class, this);
        services.register(World.class, world);
        services.register(Metrics.class, metrics);
        services.register(EngineConfig.class, config);
    }

    // ------------------------------------------------------------------
    // Instalación y ciclo de vida
    // ------------------------------------------------------------------

    /**
     * Instala una pieza antes de arrancar. Lee sus metadatos de
     * {@link EngineModule}, aplica la configuración por id y la coloca en su
     * tier.
     *
     * @param module pieza a instalar
     * @return este motor, para encadenar
     * @throws ConfigurationException si no tiene anotación, el id está
     *         duplicado o la prioridad mezcla cadencias
     */
    public Engine install(Module module) {
        Objects.requireNonNull(module, "module");
        frameLock.lock();
        try {
            if (started) {
                throw new ConfigurationException("El motor ya arrancó; usa add(...) para instalar en caliente");
            }
            installNow(module, false);
        } finally {
            frameLock.unlock();
        }
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public void add(Module module) {
        Objects.requireNonNull(module, "module");
        frameLock.lock();
        try {
            if (stopped) {
                throw new ConfigurationException("El motor está detenido; no se pueden añadir módulos");
            }
            EngineModule metadata = metadata(module);
            String id = normalizeId(metadata);
            if (!started) {
                installNow(module, false);
                return;
            }
            if (byId.containsKey(id) || knownIds.contains(id) || !pendingAddIds.add(id)) {
                throw new ConfigurationException("Ya hay un módulo con id '" + id + "'");
            }
            pendingOps.add(new AddOp(module));
            EngineLog.info("motor", "alta en caliente pendiente: '" + id + "'");
        } finally {
            frameLock.unlock();
        }
    }

    /** {@inheritDoc} */
    @Override
    public boolean remove(String id) {
        String key = requireId(id);
        frameLock.lock();
        try {
            if (!started) {
                return removeNow(key);
            }
            boolean present = byId.containsKey(key) || pendingAddIds.contains(key);
            if (present) {
                pendingOps.add(new RemoveOp(key));
            }
            return present;
        } finally {
            frameLock.unlock();
        }
    }

    /** {@inheritDoc} */
    @Override
    public boolean hasModule(String id) {
        String key = requireId(id);
        frameLock.lock();
        try {
            return byId.containsKey(key) || pendingAddIds.contains(key);
        } finally {
            frameLock.unlock();
        }
    }

    /**
     * Arranca el motor: valida la configuración y llama a {@code onStart} en
     * orden de prioridad. Es idempotente.
     */
    public void start() {
        frameLock.lock();
        try {
            startLocked();
        } finally {
            frameLock.unlock();
        }
    }

    private void startLocked() {
        if (started) {
            return;
        }
        if (stopped) {
            throw new ConfigurationException("El motor ya está detenido");
        }
        validateConfiguration();
        started = true;
        applyPendingOps();
        for (Tier tier : tiers) {
            for (RegisteredModule module : tier.modules) {
                startModule(module);
            }
        }
        EngineLog.info("motor", "iniciado con " + modules.size() + " módulo(s), paso fijo "
                + format(config.fixedStepSeconds()) + " s, escala " + format(timeScale));
    }

    /** Detiene el motor y llama a {@code onStop} en orden inverso. Idempotente. */
    public void stop() {
        frameLock.lock();
        try {
            stopLocked();
        } finally {
            frameLock.unlock();
        }
    }

    private void stopLocked() {
        if (stopped) {
            return;
        }
        stopped = true;
        shutdownRequested.set(true);
        pendingOps.clear();
        pendingAddIds.clear();

        for (int i = tiers.size() - 1; i >= 0; i--) {
            Tier tier = tiers.get(i);
            for (int j = tier.modules.size() - 1; j >= 0; j--) {
                stopModule(tier.modules.get(j));
            }
        }
        workers.shutdown();
        EngineLog.info("motor", "detenido");
    }

    private void startModule(RegisteredModule module) {
        if (module.started) {
            return;
        }
        module.started = true;
        try {
            module.instance.onStart(services);
        } catch (Exception e) {
            module.disabled = true;
            EngineLog.error("motor", "el módulo '" + module.id + "' falló en onStart y queda desactivado", e);
        }
    }

    private void stopModule(RegisteredModule module) {
        if (!module.started) {
            return;
        }
        try {
            module.instance.onStop();
        } catch (Exception e) {
            EngineLog.error("motor", "el módulo '" + module.id + "' falló en onStop", e);
        }
    }

    // ------------------------------------------------------------------
    // Bucle
    // ------------------------------------------------------------------

    /**
     * Avanza un frame. Es el punto de entrada determinista para tests y para
     * quien quiera conducir el motor con su propio reloj.
     *
     * @param frameDeltaSeconds tiempo real del frame; debe ser finito y no negativo
     * @return resumen del frame ejecutado
     */
    public FrameReport tick(double frameDeltaSeconds) {
        if (!Double.isFinite(frameDeltaSeconds) || frameDeltaSeconds < 0) {
            throw new IllegalArgumentException("frameDeltaSeconds debe ser finito y >= 0, recibido " + frameDeltaSeconds);
        }

        frameLock.lock();
        try {
            if (!started) {
                startLocked();
            }
            if (stopped) {
                return new FrameReport(frameIndex, 0, 0, alpha(), paused);
            }

            applyPendingOps();

            double scaledDelta = paused ? 0.0 : frameDeltaSeconds * timeScale;
            if (!paused) {
                accumulator += scaledDelta;
            }

            boolean forcedStep = stepRequested;
            stepRequested = false;

            int steps = (int) Math.floor(accumulator / config.fixedStepSeconds() + EPSILON);
            if (forcedStep && paused) {
                steps = 1;
            }

            if (steps > config.maxCatchUpSteps()) {
                steps = config.maxCatchUpSteps();
                accumulator = 0.0;
                warnDroppedTime();
            }

            if (!paused) {
                accumulator -= steps * config.fixedStepSeconds();
                if (accumulator < 0.0) {
                    accumulator = 0.0;
                }
            }

            double alpha = alpha();
            long currentFrame = frameIndex;
            FrameContext frameContext = new FrameContext(
                    currentFrame,
                    frameDeltaSeconds,
                    alpha,
                    elapsedSeconds,
                    paused,
                    timeScale
            );

            int calls = 0;
            for (Tier tier : tiers) {
                if (tier.cadence == Cadence.FIXED) {
                    for (int step = 0; step < steps; step++) {
                        calls += runTier(tier, step, steps, alpha, frameContext);
                    }
                } else {
                    calls += runTier(tier, 0, 0, alpha, frameContext);
                }
            }

            elapsedSeconds += frameDeltaSeconds;
            frameIndex++;
            metrics.frame(frameDeltaSeconds, steps, alpha, paused);
            return new FrameReport(currentFrame, steps, calls, alpha, paused);
        } finally {
            frameLock.unlock();
        }
    }

    /**
     * Corre el bucle hasta que alguien pida el apagado o se alcance el límite
     * configurado. Bloquea el hilo que lo llama.
     *
     * @return número de frames ejecutados
     */
    public long run() {
        return runInternal(config.frameLimit());
    }

    /** Igual que {@link #run()} con un límite explícito; negativo = sin límite.
     *
     * @param maxFrames máximo de frames; negativo = sin límite
     * @return número de frames ejecutados
     */
    public long run(long maxFrames) {
        return runInternal(maxFrames);
    }

    private long runInternal(long maxFrames) {
        long frames = 0;
        try {
            start();
            // El primer delta se mide después de crear ventana, shaders y
            // recursos: el arranque no debe contarse como tiempo de juego.
            long last = System.nanoTime();
            while (!shutdownRequested.get() && (maxFrames < 0 || frames < maxFrames)) {
                long now = System.nanoTime();
                double delta = (now - last) / 1_000_000_000.0;
                last = now;

                FrameReport report = tick(delta);
                frames++;
                pace(report, now);
            }
        } finally {
            stop();
        }
        return frames;
    }

    private void pace(FrameReport report, long frameStartNanos) {
        double targetHz = config.targetHz();
        if (targetHz > 0) {
            long interval = (long) (1_000_000_000.0 / targetHz);
            long elapsed = System.nanoTime() - frameStartNanos;
            long remaining = interval - elapsed;
            if (remaining > 0) {
                LockSupport.parkNanos(remaining);
            }
        } else if (report.calls() == 0) {
            // Nada se ejecutó: no tiene sentido girar en vacío. Un frame con
            // trabajo real no se frena.
            LockSupport.parkNanos(IDLE_PARK_NANOS);
        }
    }

    private int runTier(Tier tier, int step, int totalSteps, double alpha, FrameContext frameContext) {
        int active = 0;
        for (RegisteredModule module : tier.modules) {
            if (!module.disabled) {
                active++;
            }
        }
        if (active == 0) {
            return 0;
        }

        if (tier.modules.size() == 1) {
            runOne(tier.modules.get(0), step, totalSteps, alpha, frameContext);
            return 1;
        }

        CountDownLatch latch = new CountDownLatch(active);
        AtomicReference<Throwable> fatal = new AtomicReference<>();
        for (RegisteredModule module : tier.modules) {
            if (module.disabled) {
                continue;
            }
            workers.execute(() -> {
                try {
                    runOne(module, step, totalSteps, alpha, frameContext);
                } catch (Throwable t) {
                    fatal.compareAndSet(null, t);
                } finally {
                    latch.countDown();
                }
            });
        }

        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new EngineException("Se interrumpió la espera del tier " + tier.priority, e);
        }

        Throwable failure = fatal.get();
        if (failure instanceof Error error) {
            throw error;
        }
        if (failure != null) {
            throw new EngineException("Un módulo del tier " + tier.priority + " falló de forma fatal", failure);
        }
        return active;
    }

    private void runOne(RegisteredModule module, int step, int totalSteps,
                        double alpha, FrameContext frameContext) {
        if (module.disabled) {
            return;
        }
        long timer = metrics.timer();
        boolean failed = false;
        try {
            if (module.cadence == Cadence.FIXED) {
                StepContext context = new StepContext(
                        frameIndex,
                        step,
                        totalSteps,
                        config.fixedStepSeconds(),
                        alpha
                );
                if (module.instance instanceof EntitySystem system) {
                    system.onFixedStep(world, context);
                } else {
                    ((FixedStep) module.instance).onFixedStep(context);
                }
            } else {
                ((FreeStep) module.instance).onFrame(frameContext);
            }
        } catch (Exception e) {
            failed = true;
            module.disabled = true;
            EngineLog.error("motor", "el módulo '" + module.id
                    + "' lanzó una excepción y queda desactivado hasta el próximo arranque", e);
        } finally {
            metrics.record(module.id, timer, failed);
        }
    }

    private void warnDroppedTime() {
        if (timeDropWarned) {
            return;
        }
        timeDropWarned = true;
        EngineLog.warn("motor", "se descartó tiempo de simulación: el frame superó "
                + config.maxCatchUpSteps() + " pasos de " + format(config.fixedStepSeconds())
                + " s. Sube --max-steps o baja el coste por frame.");
    }

    // ------------------------------------------------------------------
    // Control
    // ------------------------------------------------------------------

    /** {@inheritDoc} */
    @Override
    public void requestShutdown() {
        shutdownRequested.set(true);
    }

    /** {@inheritDoc} */
    @Override
    public boolean isPaused() {
        return paused;
    }

    /** {@inheritDoc} */
    @Override
    public void pause() {
        paused = true;
    }

    /** {@inheritDoc} */
    @Override
    public void resume() {
        paused = false;
    }

    /** {@inheritDoc} */
    @Override
    public void timeScale(double scale) {
        if (!Double.isFinite(scale) || scale < 0) {
            throw new ConfigurationException("timeScale debe ser finito y >= 0, recibido " + scale);
        }
        this.timeScale = scale;
    }

    /** {@inheritDoc} */
    @Override
    public double timeScale() {
        return timeScale;
    }

    /** {@inheritDoc} */
    @Override
    public void stepOnce() {
        stepRequested = true;
    }

    // ------------------------------------------------------------------
    // Consulta
    // ------------------------------------------------------------------

    /** @return la configuración resuelta del motor */
    public EngineConfig config() {
        return config;
    }

    /** @return el registro de servicios */
    public EngineServices services() {
        return services;
    }

    /** @return el mundo ECS del motor */
    public World world() {
        return world;
    }

    /** @return las métricas del bucle */
    public Metrics metrics() {
        return metrics;
    }

    /** @return índice del frame actual */
    public long frameIndex() {
        return frameIndex;
    }

    /** Piezas instaladas, en orden de ejecución.
     *
     * @return lista inmutable de descripciones
     */
    public List<ModuleInfo> listModules() {
        frameLock.lock();
        try {
            List<ModuleInfo> infos = new ArrayList<>(modules.size());
            for (Tier tier : tiers) {
                for (RegisteredModule module : tier.modules) {
                    infos.add(new ModuleInfo(module.id, module.priority, module.cadence, !module.disabled));
                }
            }
            return List.copyOf(infos);
        } finally {
            frameLock.unlock();
        }
    }

    /** Valida ids configurados y la composición de tiers. */
    public void validateConfiguration() {
        frameLock.lock();
        try {
            List<String> unknown = config.moduleSettings().keySet().stream()
                    .filter(id -> !knownIds.contains(id))
                    .sorted()
                    .toList();
            if (!unknown.isEmpty()) {
                List<String> known = knownIds.stream().sorted().toList();
                throw new ConfigurationException("La configuración menciona módulos que no existen: "
                        + String.join(", ", unknown) + ". Ids conocidos: "
                        + (known.isEmpty() ? "ninguno" : String.join(", ", known)));
            }
        } finally {
            frameLock.unlock();
        }
    }

    // ------------------------------------------------------------------
    // Interno
    // ------------------------------------------------------------------

    private void installNow(Module instance, boolean hot) {
        EngineModule metadata = metadata(instance);
        String id = normalizeId(metadata);
        if (knownIds.contains(id) || byId.containsKey(id)) {
            throw new ConfigurationException("Ya hay un módulo con id '" + id + "'");
        }

        EngineConfig.ModuleSettings settings = config.settingsFor(id).orElse(null);
        if (settings != null && !settings.enabled()) {
            knownIds.add(id);
            EngineLog.info("motor", "módulo '" + id + "' desactivado por configuración");
            return;
        }

        int priority = settings != null && settings.priority() != null
                ? settings.priority()
                : metadata.priority();
        Cadence cadence = cadenceOf(instance);

        RegisteredModule registered = new RegisteredModule(
                instance, id, priority, cadence, metadata.autoInstall());

        modules.add(registered);
        byId.put(id, registered);
        knownIds.add(id);
        metrics.register(id);

        try {
            rebuildTiers();
        } catch (RuntimeException e) {
            modules.remove(registered);
            byId.remove(id);
            knownIds.remove(id);
            metrics.unregister(id);
            rebuildTiers();
            throw e;
        }

        if (hot) {
            startModule(registered);
        }
        EngineLog.info("motor", "instalado '" + id + "' prioridad " + priority
                + " (" + (cadence == Cadence.FIXED ? "paso fijo" : "libre") + ")");
    }

    private boolean removeNow(String id) {
        RegisteredModule module = byId.get(id);
        if (module == null) {
            return false;
        }
        stopModule(module);
        modules.remove(module);
        byId.remove(id);
        knownIds.remove(id);
        metrics.unregister(id);
        rebuildTiers();
        EngineLog.info("motor", "quitado '" + id + "'");
        return true;
    }

    private void applyPendingOps() {
        PendingOp operation;
        while ((operation = pendingOps.poll()) != null) {
            if (operation instanceof AddOp add) {
                String id = normalizeId(metadata(add.module));
                pendingAddIds.remove(id);
                try {
                    installNow(add.module, true);
                } catch (RuntimeException e) {
                    EngineLog.error("motor", "no se pudo añadir '" + id + "' en caliente", e);
                }
            } else if (operation instanceof RemoveOp remove) {
                removeNow(remove.id);
            }
        }
    }

    private void rebuildTiers() {
        Map<Integer, List<RegisteredModule>> grouped = new TreeMap<>();
        for (RegisteredModule module : modules) {
            grouped.computeIfAbsent(module.priority, ignored -> new ArrayList<>()).add(module);
        }

        List<Tier> rebuilt = new ArrayList<>(grouped.size());
        for (Map.Entry<Integer, List<RegisteredModule>> entry : grouped.entrySet()) {
            List<RegisteredModule> tierModules = entry.getValue();
            Cadence cadence = tierModules.get(0).cadence;
            List<String> mixed = new ArrayList<>();
            for (RegisteredModule module : tierModules) {
                mixed.add(module.id + "=" + (module.cadence == Cadence.FIXED ? "fijo" : "libre"));
            }
            boolean hasFixed = tierModules.stream().anyMatch(module -> module.cadence == Cadence.FIXED);
            boolean hasFree = tierModules.stream().anyMatch(module -> module.cadence == Cadence.FREE);
            if (hasFixed && hasFree) {
                throw new ConfigurationException("La prioridad " + entry.getKey()
                        + " mezcla módulos de paso fijo y libres: " + String.join(", ", mixed)
                        + ". Usa prioridades distintas para cadencias distintas.");
            }
            rebuilt.add(new Tier(entry.getKey(), cadence, List.copyOf(tierModules)));
        }
        this.tiers = List.copyOf(rebuilt);
    }

    private double alpha() {
        double value = accumulator / config.fixedStepSeconds();
        return Math.max(0.0, Math.min(value, 0.999999999));
    }

    private static Cadence cadenceOf(Module module) {
        boolean fixed = module instanceof FixedStep || module instanceof EntitySystem;
        boolean free = module instanceof FreeStep;
        if (fixed && free) {
            throw new ConfigurationException("El módulo " + module.getClass().getName()
                    + " no puede ser de paso fijo y libre a la vez; elige una cadencia");
        }
        if (!fixed && !free) {
            throw new ConfigurationException("El módulo " + module.getClass().getName()
                    + " no implementa FixedStep, FreeStep ni EntitySystem");
        }
        return fixed ? Cadence.FIXED : Cadence.FREE;
    }

    private static EngineModule metadata(Module module) {
        EngineModule metadata = module.getClass().getAnnotation(EngineModule.class);
        if (metadata == null) {
            throw new ConfigurationException("La clase " + module.getClass().getName()
                    + " no tiene @EngineModule; no se puede agendar");
        }
        return metadata;
    }

    private static String normalizeId(EngineModule metadata) {
        String id = metadata.id().trim();
        if (id.isEmpty()) {
            throw new ConfigurationException("@EngineModule.id() no puede estar vacío");
        }
        return id;
    }

    private static String requireId(String id) {
        Objects.requireNonNull(id, "id");
        String trimmed = id.trim();
        if (trimmed.isEmpty()) {
            throw new ConfigurationException("El id de un módulo no puede estar vacío");
        }
        return trimmed;
    }

    private static String format(double value) {
        return String.format(java.util.Locale.ROOT, "%.4f", value);
    }

    private static final class RegisteredModule {
        private final Module instance;
        private final String id;
        private final int priority;
        private final Cadence cadence;
        private final boolean autoInstall;
        private volatile boolean disabled;
        private boolean started;

        private RegisteredModule(Module instance, String id, int priority,
                                 Cadence cadence, boolean autoInstall) {
            this.instance = instance;
            this.id = id;
            this.priority = priority;
            this.cadence = cadence;
            this.autoInstall = autoInstall;
        }
    }

    private record Tier(int priority, Cadence cadence, List<RegisteredModule> modules) {
    }

    private sealed interface PendingOp permits AddOp, RemoveOp {
    }

    private record AddOp(Module module) implements PendingOp {
    }

    private record RemoveOp(String id) implements PendingOp {
    }
}
