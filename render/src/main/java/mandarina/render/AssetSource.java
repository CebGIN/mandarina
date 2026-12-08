package mandarina.render;

import java.io.IOException;
import java.io.InputStream;

/** Origen de bytes de un asset: classpath, disco o cualquier otro contenedor. */
public interface AssetSource {

    /**
     * Abre el recurso indicado. El llamador cierra el stream.
     *
     * @param path ruta lógica, con separadores {@code /}
     * @return el contenido del recurso
     * @throws IOException si no existe o no se puede leer
     */
    InputStream open(String path) throws IOException;

    /** Descripción legible del origen, para mensajes de error. */
    String describe();
}
