package mandarina.core;

/** Error base del motor: algo está mal configurado o no se puede continuar. */
public class EngineException extends RuntimeException {

    /** @param message descripción del fallo */
    public EngineException(String message) {
        super(message);
    }

    /** @param message descripción del fallo
     *  @param cause   causa original */
    public EngineException(String message, Throwable cause) {
        super(message, cause);
    }
}
