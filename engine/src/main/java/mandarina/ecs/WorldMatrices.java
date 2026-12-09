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
}
