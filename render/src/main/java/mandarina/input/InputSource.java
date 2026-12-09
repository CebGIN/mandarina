package mandarina.input;

/**
 * Fuente de estado de entrada que consume {@link Input}.
 *
 * <p>La implementación habitual es {@code mandarina.render.Window}, pero el
 * contrato no menciona GLFW. Eso permite probar acciones y ejes con una fuente
 * falsa y, si algún día se añade otro backend, reutilizar {@link InputMap} y
 * {@link Input} sin cambios.
 *
 * <p>Los métodos "pressed" deben devolver {@code true} solo durante el frame en
 * que ocurrió la pulsación. Limpiar ese estado es responsabilidad de la fuente.
 */
public interface InputSource {

    /**
     * @param key tecla consultada
     * @return {@code true} si está mantenida
     */
    boolean isKeyDown(Key key);

    /**
     * @param key tecla consultada
     * @return {@code true} si se pulsó en este frame
     */
    boolean wasKeyPressed(Key key);

    /**
     * @param button botón consultado
     * @return {@code true} si está mantenido
     */
    boolean isMouseDown(MouseButton button);

    /**
     * @param button botón consultado
     * @return {@code true} si se pulsó en este frame
     */
    boolean wasMousePressed(MouseButton button);

    /**
     * @param button botón consultado
     * @return {@code true} si se soltó en este frame
     */
    boolean wasMouseReleased(MouseButton button);

    /** @return posición X del cursor en coordenadas de framebuffer */
    float mouseX();

    /** @return posición Y del cursor en coordenadas de framebuffer */
    float mouseY();

    /** @return movimiento horizontal acumulado del cursor en este frame */
    float mouseDeltaX();

    /** @return movimiento vertical acumulado del cursor en este frame */
    float mouseDeltaY();

    /** @return desplazamiento acumulado de la rueda en este frame */
    float scrollDelta();

    /**
     * Activa o desactiva la captura del cursor.
     *
     * @param captured {@code true} para ocultar y bloquear el cursor
     */
    void setCursorCaptured(boolean captured);

    /** @return {@code true} si el cursor está capturado */
    boolean isCursorCaptured();
}
