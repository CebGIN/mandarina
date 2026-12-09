package mandarina.render;

/**
 * Resuelve la esquina superior izquierda de un elemento a partir de su
 * {@link Anchor} y del tamaño actual de la ventana.
 *
 * <p>Los offsets siempre se suman a la posición base del ancla. Para las anclas
 * de la derecha o de abajo, un offset negativo deja margen hacia el interior.
 * Esta clase no toca OpenGL, así que se puede probar sin ventana.
 */
final class AnchorMath {

    private AnchorMath() {
    }

    /**
     * @param anchor      punto de referencia
     * @param parentWidth ancho de la ventana
     * @param width       ancho del elemento
     * @param offsetX     desplazamiento desde el ancla
     * @return coordenada X de la esquina superior izquierda
     */
    static float originX(Anchor anchor, float parentWidth, float width, float offsetX) {
        float base = switch (anchor) {
            case TOP_LEFT, CENTER_LEFT, BOTTOM_LEFT -> 0f;
            case TOP_CENTER, CENTER, BOTTOM_CENTER -> (parentWidth - width) * 0.5f;
            case TOP_RIGHT, CENTER_RIGHT, BOTTOM_RIGHT -> parentWidth - width;
        };
        return base + offsetX;
    }

    /**
     * @param anchor       punto de referencia
     * @param parentHeight alto de la ventana
     * @param height       alto del elemento
     * @param offsetY      desplazamiento desde el ancla
     * @return coordenada Y de la esquina superior izquierda
     */
    static float originY(Anchor anchor, float parentHeight, float height, float offsetY) {
        float base = switch (anchor) {
            case TOP_LEFT, TOP_CENTER, TOP_RIGHT -> 0f;
            case CENTER_LEFT, CENTER, CENTER_RIGHT -> (parentHeight - height) * 0.5f;
            case BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT -> parentHeight - height;
        };
        return base + offsetY;
    }
}
