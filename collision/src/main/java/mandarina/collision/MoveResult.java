package mandarina.collision;

import mandarina.ecs.Entity;
import mandarina.math.Vec3;

import java.util.List;

/**
 * Resultado de {@link CollisionWorld#move}.
 *
 * @param translation  desplazamiento real aplicado (puede ser menor que el deseado)
 * @param grounded     si el cuerpo terminó apoyado sobre una superficie
 * @param groundNormal normal de la superficie de apoyo; {@link Vec3#ZERO} si no hay
 * @param contacts     entidades con las que hubo contacto
 */
public record MoveResult(Vec3 translation, boolean grounded, Vec3 groundNormal, List<Entity> contacts) {

    public MoveResult {
        contacts = List.copyOf(contacts);
    }
}
