package mandarina.ecs;

import mandarina.math.Mat4;
import mandarina.math.Transform;

/**
 * Resolución de la matriz espacial de una entidad.
 *
 * <p>{@link MatrixTransform} es la fuente canónica. {@link Transform} queda
 * como atajo de compatibilidad para la demo y los ejemplos; si ambos existen,
 * gana la matriz.
 */
public final class WorldMatrices {

    private WorldMatrices() {
    }

    /**
     * @param world  mundo de la entidad
     * @param entity entidad viva
     * @return la matriz de mundo, o {@code null} si no tiene componente espacial
     */
    public static Mat4 matrixOf(World world, Entity entity) {
        MatrixTransform matrix = world.get(entity, MatrixTransform.class);
        if (matrix != null) {
            return matrix.matrix();
        }
        Transform transform = world.get(entity, Transform.class);
        return transform == null ? null : transform.toMatrix();
    }

    /**
     * Matriz de render interpolada entre el último paso fijo y el estado
     * actual.
     *
     * <p>Si la entidad tiene {@link PreviousTransform}, interpola con
     * {@code alpha}; si no, devuelve la matriz actual. {@link MatrixTransform}
     * mantiene su precedencia y no se interpola en esta versión.
     *
     * @param world  mundo de la entidad
     * @param entity entidad viva
     * @param alpha  fracción del frame en {@code [0, 1]}
     * @return la matriz de mundo, o {@code null} si no hay componente espacial
     */
    public static Mat4 interpolatedMatrix(World world, Entity entity, float alpha) {
        if (!Float.isFinite(alpha)) {
            throw new IllegalArgumentException("alpha debe ser finito: " + alpha);
        }

        MatrixTransform matrix = world.get(entity, MatrixTransform.class);
        if (matrix != null) {
            return matrix.matrix();
        }

        Transform current = world.get(entity, Transform.class);
        if (current == null) {
            return null;
        }

        PreviousTransform previous = world.get(entity, PreviousTransform.class);
        if (previous == null) {
            return current.toMatrix();
        }
        return Transform.lerp(previous.transform(), current, alpha).toMatrix();
    }
}
