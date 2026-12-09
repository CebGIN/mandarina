package mandarina.collision;

/**
 * Parámetros de {@link CollisionWorld#move}.
 *
 * @param maxSubstep   longitud máxima de cada subpaso (evita tunneling)
 * @param stepHeight   altura máxima de escalón; 0 lo desactiva
 * @param layerMask    capas de los colliders que bloquean el movimiento
 * @param maxIterations iteraciones máximas de deslizamiento por subpaso
 */
public record MoveSettings(float maxSubstep, float stepHeight, int layerMask, int maxIterations) {

    public static final int ALL_LAYERS = 0x7FFFFFFF;

    public MoveSettings {
        if (!(maxSubstep > 0) || !Float.isFinite(maxSubstep)) {
            throw new IllegalArgumentException("maxSubstep debe ser finito y > 0: " + maxSubstep);
        }
        if (stepHeight < 0 || !Float.isFinite(stepHeight)) {
            throw new IllegalArgumentException("stepHeight debe ser finito y >= 0: " + stepHeight);
        }
        if (maxIterations < 1) {
            throw new IllegalArgumentException("maxIterations debe ser >= 1: " + maxIterations);
        }
    }

    public static MoveSettings defaults() {
        return builder().build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private float maxSubstep = 0.2f;
        private float stepHeight;
        private int layerMask = ALL_LAYERS;
        private int maxIterations = 4;

        private Builder() {
        }

        public Builder maxSubstep(float value) {
            this.maxSubstep = value;
            return this;
        }

        public Builder stepHeight(float value) {
            this.stepHeight = value;
            return this;
        }

        public Builder layerMask(int value) {
            this.layerMask = value;
            return this;
        }

        public Builder maxIterations(int value) {
            this.maxIterations = value;
            return this;
        }

        public MoveSettings build() {
            return new MoveSettings(maxSubstep, stepHeight, layerMask, maxIterations);
        }
    }
}
