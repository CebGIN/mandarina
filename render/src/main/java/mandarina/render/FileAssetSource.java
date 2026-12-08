package mandarina.render;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Carga assets desde una carpeta del disco.
 *
 * <p>Resuelve rutas relativas dentro de la raíz y rechaza cualquier intento de
 * salir de ella con {@code ..}. Es la opción para trabajar con modelos y
 * texturas editables sin recompilar.
 */
public final class FileAssetSource implements AssetSource {

    private final Path root;

    public FileAssetSource(Path root) {
        this.root = Objects.requireNonNull(root, "root").toAbsolutePath().normalize();
        if (!Files.isDirectory(this.root)) {
            throw new AssetException("La carpeta de assets no existe o no es un directorio: " + this.root);
        }
    }

    @Override
    public InputStream open(String path) throws IOException {
        String relative = Objects.requireNonNull(path, "path").replace('\\', '/');
        while (relative.startsWith("/")) {
            relative = relative.substring(1);
        }
        Path resolved = root.resolve(relative).normalize();
        if (!resolved.startsWith(root)) {
            throw new IOException("La ruta '" + path + "' sale de la carpeta de assets " + root);
        }
        if (!Files.isRegularFile(resolved)) {
            throw new IOException("No se encontró el asset '" + resolved + "'");
        }
        return Files.newInputStream(resolved);
    }

    @Override
    public String describe() {
        return "file:" + root;
    }
}
