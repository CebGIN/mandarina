package mandarina.render;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

/**
 * Carga assets desde el classpath, que es el origen por defecto de la demo.
 *
 * <p>Las rutas se escriben con {@code /}: {@code assets/models/crate.obj}.
 * Funciona igual en Linux y Windows porque el classpath usa ese separador.
 */
public final class ClasspathAssetSource implements AssetSource {

    private final String prefix;

    public ClasspathAssetSource() {
        this("");
    }

    /**
     * @param prefix prefijo opcional, por ejemplo {@code "assets/"}
     */
    public ClasspathAssetSource(String prefix) {
        String normalized = Objects.requireNonNull(prefix, "prefix").trim().replace('\\', '/');
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        if (!normalized.isEmpty() && !normalized.endsWith("/")) {
            normalized += "/";
        }
        this.prefix = normalized;
    }

    @Override
    public InputStream open(String path) throws IOException {
        String resource = normalize(path);
        String full = prefix + resource;
        ClassLoader context = Thread.currentThread().getContextClassLoader();
        InputStream stream = context == null ? null : context.getResourceAsStream(full);
        if (stream == null) {
            stream = ClasspathAssetSource.class.getClassLoader().getResourceAsStream(full);
        }
        if (stream == null) {
            throw new IOException("No se encontró el recurso de classpath '" + full
                    + "'. Colócalo bajo src/main/resources.");
        }
        return stream;
    }

    @Override
    public String describe() {
        return "classpath:/" + prefix;
    }

    private static String normalize(String path) {
        Objects.requireNonNull(path, "path");
        String normalized = path.trim().replace('\\', '/');
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("La ruta del asset no puede estar vacía");
        }
        return normalized;
    }
}
