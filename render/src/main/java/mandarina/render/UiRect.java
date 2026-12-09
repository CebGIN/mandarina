package mandarina.render;

import java.util.Objects;

/**
 * Rectángulo en píxeles de pantalla, con origen arriba a la izquierda.
 *
 * <p>Es un valor inmutable y sin dependencias de OpenGL. Lo usan el layout, la
 * interacción y los widgets.
 *
 * @param x      coordenada X de la esquina superior izquierda
 * @param y      coordenada Y de la esquina superior izquierda
 * @param width  ancho en píxeles
 * @param height alto en píxeles
 */
public record UiRect(float x, float y, float width, float height) {

    public UiRect {
        requireFinite(x, "x");
        requireFinite(y, "y");
        requireFinite(width, "width");
        requireFinite(height, "height");
        if (width < 0 || height < 0) {
            throw new IllegalArgumentException("El rectángulo no puede tener tamaño negativo: "
                    + width + "x" + height);
        }
    }

    /** @return coordenada X del borde derecho */
    public float right() {
        return x + width;
    }

    /** @return coordenada Y del borde inferior */
    public float bottom() {
        return y + height;
    }

    /** @return centro horizontal */
    public float centerX() {
        return x + width * 0.5f;
    }

    /** @return centro vertical */
    public float centerY() {
        return y + height * 0.5f;
    }

    /**
     * @param pointX coordenada X
     * @param pointY coordenada Y
     * @return {@code true} si el punto cae dentro del rectángulo
     */
    public boolean contains(float pointX, float pointY) {
        return pointX >= x && pointX < right() && pointY >= y && pointY < bottom();
    }

    /**
     * @param padding margen interior
     * @return el rectángulo reducido por el margen
     */
    public UiRect inset(UiInsets padding) {
        Objects.requireNonNull(padding, "padding");
        float newWidth = Math.max(0, width - padding.horizontal());
        float newHeight = Math.max(0, height - padding.vertical());
        return new UiRect(x + padding.left(), y + padding.top(), newWidth, newHeight);
    }

    /**
     * @param amount margen uniforme
     * @return el rectángulo reducido por el margen
     */
    public UiRect inset(float amount) {
        return inset(UiInsets.all(amount));
    }

    /**
     * @param deltaX desplazamiento horizontal
     * @param deltaY desplazamiento vertical
     * @return el rectángulo desplazado
     */
    public UiRect translate(float deltaX, float deltaY) {
        return new UiRect(x + deltaX, y + deltaY, width, height);
    }

    /**
     * @param newWidth  nuevo ancho
     * @param newHeight nuevo alto
     * @return el mismo origen con el tamaño indicado
     */
    public UiRect withSize(float newWidth, float newHeight) {
        return new UiRect(x, y, newWidth, newHeight);
    }

    private static void requireFinite(float value, String name) {
        if (!Float.isFinite(value)) {
            throw new IllegalArgumentException(name + " debe ser finito: " + value);
        }
    }
}
