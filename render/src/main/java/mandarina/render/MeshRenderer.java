package mandarina.render;

import mandarina.math.Vec3;

import java.util.Objects;

/**
 * Componente que marca una entidad como dibujable.
 *
 * <p>Un {@link Model} puede compartirse entre muchas entidades; {@code tint}
 * multiplica su color o textura. El constructor de un solo color conserva la
 * API anterior y dibuja el cubo unitario.
 *
 * @param model modelo con malla y textura opcional
 * @param tint  color multiplicativo, canales en {@code [0, 1]}
 */
public record MeshRenderer(Model model, Vec3 tint) {

    public MeshRenderer {
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(tint, "tint");
        if (tint.x() < 0 || tint.y() < 0 || tint.z() < 0
                || tint.x() > 1 || tint.y() > 1 || tint.z() > 1) {
            throw new IllegalArgumentException("El tinte debe estar en [0, 1]: " + tint);
        }
    }

    /** Atajo de compatibilidad: cubo unitario con el color indicado. */
    public MeshRenderer(Vec3 color) {
        this(Model.CUBE, color);
    }
}
