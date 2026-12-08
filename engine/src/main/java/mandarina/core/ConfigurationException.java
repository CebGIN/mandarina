package mandarina.core;

/** Configuración inválida: ids desconocidos, prioridades mezcladas, flags mal formados. */
public final class ConfigurationException extends EngineException {

    /** @param message descripción del problema de configuración */
    public ConfigurationException(String message) {
        super(message);
    }

    /** @param message descripción del problema
     *  @param cause   causa original */
    public ConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
