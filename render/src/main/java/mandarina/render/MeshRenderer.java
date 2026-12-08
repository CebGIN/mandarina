package mandarina.render;

import mandarina.math.Vec3;

/**
 * Componente que marca una entidad como dibujable como cubo.
 *
 * @param color color base en RGB, cada canal en {@code [0, 1]}
 */
public record MeshRenderer(Vec3 color) {

    public MeshRenderer {
        if (color.x() < 0 || color.y() < 0 || color.z() < 0
                || color.x() > 1 || color.y() > 1 || color.z() > 1) {
            throw new IllegalArgumentException("El color debe estar en [0, 1]: " + color);
        }
    }
}
