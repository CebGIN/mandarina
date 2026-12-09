package mandarina.collision;

import mandarina.math.Vec3;

import java.util.Objects;

/** Rayo con dirección normalizada. */
public record Ray(Vec3 origin, Vec3 direction) {

    public Ray {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(direction, "direction");
        if (direction.lengthSquared() == 0) {
            throw new IllegalArgumentException("La dirección del rayo no puede ser cero");
        }
        direction = direction.normalize();
    }
}
