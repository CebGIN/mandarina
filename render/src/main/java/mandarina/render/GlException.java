package mandarina.render;

/** Fallo al inicializar GLFW/OpenGL o al compilar shaders. */
public final class GlException extends RuntimeException {

    public GlException(String message) {
        super(message);
    }

    public GlException(String message, Throwable cause) {
        super(message, cause);
    }
}
