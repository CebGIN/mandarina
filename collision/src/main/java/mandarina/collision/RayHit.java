package mandarina.collision;

import mandarina.ecs.Entity;
import mandarina.math.Vec3;

/**
 * Impacto de un rayo contra un collider.
 *
 * @param entity   entidad golpeada
 * @param distance distancia desde el origen
 * @param point    punto de impacto en mundo
 * @param normal   normal de la superficie en mundo
 * @param layer    capa del collider
 */
public record RayHit(Entity entity, float distance, Vec3 point, Vec3 normal, int layer) {
}
