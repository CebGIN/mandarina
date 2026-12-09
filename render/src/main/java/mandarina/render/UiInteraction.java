package mandarina.render;

/**
 * Resultado de interactuar con un widget en el frame actual.
 *
 * @param id       identidad del widget
 * @param hovered  el cursor está encima
 * @param pressed  se acaba de pulsar sobre el widget
 * @param held     el botón sigue pulsado sobre el widget
 * @param released el botón se soltó sobre el widget
 * @param clicked  hubo activación con ratón o teclado
 * @param focused  el widget tiene el foco de teclado
 */
public record UiInteraction(UiId id, boolean hovered, boolean pressed,
                            boolean held, boolean released, boolean clicked,
                            boolean focused) {

    /** @return {@code true} si el widget está siendo pulsado o arrastrado */
    public boolean active() {
        return pressed || held;
    }
}
