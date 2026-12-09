package mandarina.render;

/**
 * Márgenes interiores de un contenedor de UI.
 *
 * @param top    margen superior
 * @param right  margen derecho
 * @param bottom margen inferior
 * @param left   margen izquierdo
 */
public record UiInsets(float top, float right, float bottom, float left) {

    public static final UiInsets NONE = new UiInsets(0, 0, 0, 0);

    public UiInsets {
        requireFinite(top, "top");
        requireFinite(right, "right");
        requireFinite(bottom, "bottom");
        requireFinite(left, "left");
        if (top < 0 || right < 0 || bottom < 0 || left < 0) {
            throw new IllegalArgumentException("Los márgenes no pueden ser negativos");
        }
    }

    /** @return margen uniforme en los cuatro lados */
    public static UiInsets all(float amount) {
        return new UiInsets(amount, amount, amount, amount);
    }

    /** @return margen horizontal y vertical */
    public static UiInsets symmetric(float horizontal, float vertical) {
        return new UiInsets(vertical, horizontal, vertical, horizontal);
    }

    public static UiInsets of(float top, float right, float bottom, float left) {
        return new UiInsets(top, right, bottom, left);
    }

    /** @return suma de márgenes horizontales */
    public float horizontal() {
        return left + right;
    }

    /** @return suma de márgenes verticales */
    public float vertical() {
        return top + bottom;
    }

    private static void requireFinite(float value, String name) {
        if (!Float.isFinite(value)) {
            throw new IllegalArgumentException(name + " debe ser finito: " + value);
        }
    }
}
