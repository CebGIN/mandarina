package mandarina.collision;

import mandarina.math.Vec3;

/**
 * Resultado de una penetración OBB.
 *
 * @param normal dirección de salida; apunta desde la otra caja hacia esta
 * @param depth  penetración mínima
 */
public record Penetration(Vec3 normal, float depth) {

    public Penetration {
        if (normal.lengthSquared() == 0) {
            throw new IllegalArgumentException("La normal de penetración no puede ser cero");
        }
        if (depth < 0) {
            throw new IllegalArgumentException("La profundidad no puede ser negativa: " + depth);
        }
    }
}
