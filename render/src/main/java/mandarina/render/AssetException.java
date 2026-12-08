package mandarina.render;

import mandarina.core.EngineException;

/** Error al leer, interpretar o encontrar un recurso de malla o textura. */
public final class AssetException extends EngineException {

    public AssetException(String message) {
        super(message);
    }

    public AssetException(String message, Throwable cause) {
        super(message, cause);
    }
}
