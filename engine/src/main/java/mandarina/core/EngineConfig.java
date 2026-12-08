package mandarina.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Configuración tipada del motor.
 *
 * <p>Se construye con {@link #builder()} y se puede sobrescribir con flags de
 * línea de comandos mediante {@link CommandLine}. Los valores por módulo se
 * indexan por su {@code id} y se aplican en el momento de instalarlo: permiten
 * desactivar una pieza o cambiar su prioridad sin recompilar.
 *
 * <pre>{@code
 * EngineConfig config = EngineConfig.builder()
 *         .fixedStep(1.0 / 60.0)
 *         .maxCatchUpSteps(8)
 *         .disable("metrics")
 *         .priority("render", 1000)
 *         .build();
 * }</pre>
 */
public final class EngineConfig {

    /** Paso de simulación por defecto: 60 Hz. */
    public static final double DEFAULT_FIXED_STEP = 1.0 / 60.0;
    /** Tope de pasos por frame por defecto. */
    public static final int DEFAULT_MAX_CATCH_UP_STEPS = 8;
    /** Ancho inicial de ventana por defecto. */
    public static final int DEFAULT_WINDOW_WIDTH = 1280;
    /** Alto inicial de ventana por defecto. */
    public static final int DEFAULT_WINDOW_HEIGHT = 720;

    private final double fixedStepSeconds;
    private final int maxCatchUpSteps;
    private final double initialTimeScale;
    private final boolean startPaused;
    private final boolean metricsEnabled;
    private final long frameLimit;
    private final double targetHz;
    private final int windowWidth;
    private final int windowHeight;
    private final boolean vsync;
    private final boolean headless;
    private final Map<String, ModuleSettings> moduleSettings;

    private EngineConfig(Builder builder) {
        this.fixedStepSeconds = builder.fixedStepSeconds;
        this.maxCatchUpSteps = builder.maxCatchUpSteps;
        this.initialTimeScale = builder.initialTimeScale;
        this.startPaused = builder.startPaused;
        this.metricsEnabled = builder.metricsEnabled;
        this.frameLimit = builder.frameLimit;
        this.targetHz = builder.targetHz;
        this.windowWidth = builder.windowWidth;
        this.windowHeight = builder.windowHeight;
        this.vsync = builder.vsync;
        this.headless = builder.headless;
        Map<String, ModuleSettings> copy = new LinkedHashMap<>();
        builder.moduleSettings.forEach((id, settings) ->
                copy.put(id, new ModuleSettings(settings.enabled, settings.priority)));
        this.moduleSettings = Collections.unmodifiableMap(copy);

        validate();
    }

    /** @return un builder con los valores por defecto */
    public static Builder builder() {
        return new Builder();
    }

    /** @return la configuración por defecto, ya validada */
    public static EngineConfig defaults() {
        return builder().build();
    }

    /** Configuración por módulo, si la hay.
     *
     * @param id id del módulo
     * @return la configuración de ese id, o vacío si no se configuró
     */
    public Optional<ModuleSettings> settingsFor(String id) {
        return Optional.ofNullable(moduleSettings.get(id));
    }

    /** Todas las entradas configuradas, en orden de inserción.
     *
     * @return mapa inmutable de id a configuración
     */
    public Map<String, ModuleSettings> moduleSettings() {
        return moduleSettings;
    }

    /** @return tamaño del paso de simulación, en segundos */
    public double fixedStepSeconds() {
        return fixedStepSeconds;
    }

    /** @return máximo de pasos de simulación por frame */
    public int maxCatchUpSteps() {
        return maxCatchUpSteps;
    }

    /** @return escala de tiempo inicial (1.0 = normal) */
    public double initialTimeScale() {
        return initialTimeScale;
    }

    /** @return si el motor arranca en pausa */
    public boolean startPaused() {
        return startPaused;
    }

    /** @return si se miden tiempos por módulo */
    public boolean metricsEnabled() {
        return metricsEnabled;
    }

    /** Límite de frames de {@link Engine#run()}; {@code -1} significa sin límite.
     *
     * @return límite de frames
     */
    public long frameLimit() {
        return frameLimit;
    }

    /** Ritmo objetivo en Hz; {@code 0} deja que el bucle corra sin límite propio.
     *
     * @return ritmo en Hz
     */
    public double targetHz() {
        return targetHz;
    }

    /** @return ancho inicial de ventana */
    public int windowWidth() {
        return windowWidth;
    }

    /** @return alto inicial de ventana */
    public int windowHeight() {
        return windowHeight;
    }

    /** @return si la ventana usa vsync */
    public boolean vsync() {
        return vsync;
    }

    /** La demo lo usa para no instalar ventana ni render.
     *
     * @return si el modo headless está activo
     */
    public boolean headless() {
        return headless;
    }

    /** @return un builder copia de esta configuración */
    public Builder toBuilder() {
        Builder builder = new Builder();
        builder.fixedStepSeconds = fixedStepSeconds;
        builder.maxCatchUpSteps = maxCatchUpSteps;
        builder.initialTimeScale = initialTimeScale;
        builder.startPaused = startPaused;
        builder.metricsEnabled = metricsEnabled;
        builder.frameLimit = frameLimit;
        builder.targetHz = targetHz;
        builder.windowWidth = windowWidth;
        builder.windowHeight = windowHeight;
        builder.vsync = vsync;
        builder.headless = headless;
        moduleSettings.forEach((id, settings) -> {
            MutableModuleSettings mutable = builder.settings(id);
            mutable.enabled = settings.enabled();
            mutable.priority = settings.priority();
        });
        return builder;
    }

    private void validate() {
        if (!(fixedStepSeconds > 0) || Double.isInfinite(fixedStepSeconds)) {
            throw new ConfigurationException("fixedStepSeconds debe ser un número positivo, recibido " + fixedStepSeconds);
        }
        if (maxCatchUpSteps < 1) {
            throw new ConfigurationException("maxCatchUpSteps debe ser >= 1, recibido " + maxCatchUpSteps);
        }
        if (!(initialTimeScale >= 0) || Double.isInfinite(initialTimeScale)) {
            throw new ConfigurationException("timeScale debe ser >= 0, recibido " + initialTimeScale);
        }
        if (frameLimit < -1) {
            throw new ConfigurationException("frameLimit debe ser -1 (sin límite) o >= 0, recibido " + frameLimit);
        }
        if (!(targetHz >= 0) || Double.isInfinite(targetHz)) {
            throw new ConfigurationException("targetHz debe ser >= 0, recibido " + targetHz);
        }
        if (targetHz > 0 && (long) (1_000_000_000.0 / targetHz) == 0) {
            throw new ConfigurationException("targetHz " + targetHz + " es más rápido de lo que el reloj puede medir");
        }
        if (windowWidth < 1 || windowHeight < 1) {
            throw new ConfigurationException("La ventana debe medir al menos 1x1, recibido "
                    + windowWidth + "x" + windowHeight);
        }
    }

    /** Configuración de una pieza concreta.
     *
     * @param enabled  si la pieza debe instalarse
     * @param priority prioridad efectiva, o {@code null} para usar la anotación
     */
    public record ModuleSettings(boolean enabled, Integer priority) {
    }

    /** Constructor mutable; {@link #build()} valida y congela. */
    public static final class Builder {

        private final Map<String, MutableModuleSettings> moduleSettings = new LinkedHashMap<>();
        private double fixedStepSeconds = DEFAULT_FIXED_STEP;
        private int maxCatchUpSteps = DEFAULT_MAX_CATCH_UP_STEPS;
        private double initialTimeScale = 1.0;
        private boolean startPaused;
        private boolean metricsEnabled = true;
        private long frameLimit = -1;
        private double targetHz;
        private int windowWidth = DEFAULT_WINDOW_WIDTH;
        private int windowHeight = DEFAULT_WINDOW_HEIGHT;
        private boolean vsync = true;
        private boolean headless;

        private Builder() {
        }

        /** @param seconds tamaño del paso, en segundos
         *  @return este builder */
        public Builder fixedStep(double seconds) {
            this.fixedStepSeconds = seconds;
            return this;
        }

        /** @param steps máximo de pasos por frame
         *  @return este builder */
        public Builder maxCatchUpSteps(int steps) {
            this.maxCatchUpSteps = steps;
            return this;
        }

        /** @param scale escala de tiempo inicial
         *  @return este builder */
        public Builder timeScale(double scale) {
            this.initialTimeScale = scale;
            return this;
        }

        /** @param paused si arranca en pausa
         *  @return este builder */
        public Builder startPaused(boolean paused) {
            this.startPaused = paused;
            return this;
        }

        /** @param enabled si se miden tiempos
         *  @return este builder */
        public Builder metrics(boolean enabled) {
            this.metricsEnabled = enabled;
            return this;
        }

        /** @param frames límite de frames; negativo = sin límite
         *  @return este builder */
        public Builder frameLimit(long frames) {
            this.frameLimit = frames;
            return this;
        }

        /** @param hz ritmo objetivo en Hz; 0 = sin límite
         *  @return este builder */
        public Builder targetHz(double hz) {
            this.targetHz = hz;
            return this;
        }

        /** @param width  ancho inicial
         *  @param height alto inicial
         *  @return este builder */
        public Builder window(int width, int height) {
            this.windowWidth = width;
            this.windowHeight = height;
            return this;
        }

        /** @param enabled si la ventana usa vsync
         *  @return este builder */
        public Builder vsync(boolean enabled) {
            this.vsync = enabled;
            return this;
        }

        /** @param headless si la demo debe evitar ventana y render
         *  @return este builder */
        public Builder headless(boolean headless) {
            this.headless = headless;
            return this;
        }

        /** @param id id del módulo
         *  @return este builder */
        public Builder enable(String id) {
            settings(id).enabled = true;
            return this;
        }

        /** @param id id del módulo
         *  @return este builder */
        public Builder disable(String id) {
            settings(id).enabled = false;
            return this;
        }

        /** @param id       id del módulo
         *  @param priority prioridad efectiva
         *  @return este builder */
        public Builder priority(String id, int priority) {
            settings(id).priority = priority;
            return this;
        }

        /** @return la configuración validada e inmutable */
        public EngineConfig build() {
            return new EngineConfig(this);
        }

        private MutableModuleSettings settings(String id) {
            String key = requireId(id);
            return moduleSettings.computeIfAbsent(key, ignored -> new MutableModuleSettings());
        }

        private static String requireId(String id) {
            Objects.requireNonNull(id, "id");
            String trimmed = id.trim();
            if (trimmed.isEmpty()) {
                throw new ConfigurationException("El id de un módulo no puede estar vacío");
            }
            return trimmed;
        }
    }

    private static final class MutableModuleSettings {
        private boolean enabled = true;
        private Integer priority;
    }
}
