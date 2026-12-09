package mandarina.render;

/**
 * Instantánea de entrada para un frame de UI.
 *
 * <p>La construye {@link UiModule} a partir del servicio de entrada y se pasa a
 * {@link Ui#beginFrame(UiInput)}. Separarla de {@code Input} mantiene la UI
 * testeable sin ventana ni GLFW.
 *
 * @param mouseX       posición X del cursor en píxeles de framebuffer
 * @param mouseY       posición Y del cursor en píxeles de framebuffer
 * @param mouseDown    botón izquierdo mantenido
 * @param mousePressed botón izquierdo pulsado en este frame
 * @param mouseReleased botón izquierdo soltado en este frame
 * @param leftPressed  flecha izquierda pulsada
 * @param rightPressed flecha derecha pulsada
 * @param upPressed    flecha arriba pulsada
 * @param downPressed  flecha abajo pulsada
 * @param tabPressed   Tab pulsado
 * @param shiftDown    Shift mantenido
 * @param enterPressed Enter pulsado
 * @param spacePressed Espacio pulsado
 * @param cursorCaptured el cursor está capturado; la UI ignora el ratón
 */
public record UiInput(float mouseX, float mouseY,
                      boolean mouseDown, boolean mousePressed, boolean mouseReleased,
                      boolean leftPressed, boolean rightPressed,
                      boolean upPressed, boolean downPressed,
                      boolean tabPressed, boolean shiftDown,
                      boolean enterPressed, boolean spacePressed,
                      boolean cursorCaptured) {

    /** Entrada inerte: sin ratón, sin teclado y con el cursor capturado. */
    public static final UiInput NONE = new UiInput(
            0, 0,
            false, false, false,
            false, false, false, false,
            false, false, false, false,
            true
    );
}
