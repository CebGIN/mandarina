package mandarina.render;

/**
 * Punto de referencia de un elemento de UI dentro de la ventana.
 *
 * <p>Los offsets se suman a la posición del ancla. Por ejemplo,
 * {@code BOTTOM_RIGHT} con offset {@code (16, 16)} deja el elemento a 16 píxeles
 * del borde inferior y derecho.
 */
public enum Anchor {

    TOP_LEFT,
    TOP_CENTER,
    TOP_RIGHT,
    CENTER_LEFT,
    CENTER,
    CENTER_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_CENTER,
    BOTTOM_RIGHT
}
