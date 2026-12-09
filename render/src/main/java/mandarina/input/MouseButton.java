package mandarina.input;

/**
 * Botones del ratón que se pueden asignar a acciones.
 *
 * <p>Los códigos coinciden con los de GLFW para que la ventana los traduzca sin
 * una tabla adicional.
 */
public enum MouseButton {

    LEFT(0),
    RIGHT(1),
    MIDDLE(2);

    private final int glfwCode;

    MouseButton(int glfwCode) {
        this.glfwCode = glfwCode;
    }

    /** Código de botón de GLFW que usa {@code Window}.
     *
     * @return el código nativo de GLFW
     */
    public int glfwCode() {
        return glfwCode;
    }
}
