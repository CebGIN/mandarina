package mandarina.render;

import mandarina.core.EngineLog;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Carga y cachea mallas y texturas en CPU.
 *
 * <p>Se puede usar antes de que exista la ventana: no toca OpenGL. El renderer
 * consume los {@link Model} resultantes y decide cuándo subirlos a GPU. Las
 * rutas son lógicas y usan {@code /}; el origen por defecto es el classpath.
 *
 * <pre>{@code
 * Assets assets = new Assets();
 * Model crate = assets.model("assets/models/crate.obj", "assets/textures/crate.png");
 * }</pre>
 */
public final class Assets {

    private final AssetSource source;
    private final Map<String, MeshData> meshes = new HashMap<>();
    private final Map<String, TextureData> textures = new HashMap<>();
    private final Map<String, Model> models = new HashMap<>();

    /** Crea un cargador de classpath. */
    public Assets() {
        this(new ClasspathAssetSource());
    }

    public Assets(AssetSource source) {
        this.source = Objects.requireNonNull(source, "source");
    }

    public AssetSource source() {
        return source;
    }

    /** Carga (o reutiliza) un OBJ. */
    public synchronized MeshData mesh(String path) {
        String key = normalize(path);
        MeshData cached = meshes.get(key);
        if (cached != null) {
            return cached;
        }
        try (InputStream input = source.open(key)) {
            MeshData mesh = ObjLoader.load(input);
            meshes.put(key, mesh);
            return mesh;
        } catch (IOException e) {
            throw new AssetException("No se pudo abrir el OBJ '" + key + "' en " + source.describe()
                    + ": " + e.getMessage(), e);
        } catch (AssetException e) {
            throw new AssetException("No se pudo interpretar el OBJ '" + key + "': " + e.getMessage(), e);
        }
    }

    /** Carga (o reutiliza) una imagen como textura CPU. */
    public synchronized TextureData texture(String path) {
        String key = normalize(path);
        TextureData cached = textures.get(key);
        if (cached != null) {
            return cached;
        }
        try (InputStream input = source.open(key)) {
            TextureData texture = ImageLoader.load(input);
            textures.put(key, texture);
            return texture;
        } catch (IOException e) {
            throw new AssetException("No se pudo abrir la textura '" + key + "' en " + source.describe()
                    + ": " + e.getMessage(), e);
        } catch (AssetException e) {
            throw new AssetException("No se pudo interpretar la textura '" + key + "': " + e.getMessage(), e);
        }
    }

    /** Carga un OBJ sin textura. */
    public synchronized Model model(String meshPath) {
        return model(meshPath, null);
    }

    /** Carga un OBJ con una textura explícita; el resultado se cachea. */
    public synchronized Model model(String meshPath, String texturePath) {
        String meshKey = normalize(meshPath);
        String textureKey = texturePath == null ? "" : normalize(texturePath);
        String key = meshKey + "|" + textureKey;
        Model cached = models.get(key);
        if (cached != null) {
            return cached;
        }

        MeshData mesh = mesh(meshKey);
        TextureData texture = textureKey.isEmpty() ? null : texture(textureKey);
        if (texture != null && !mesh.hasTexCoords()) {
            EngineLog.warn("assets", "el modelo '" + meshKey + "' no tiene coordenadas UV; "
                    + "la textura '" + textureKey + "' se verá como un color plano. Añade 'vt' al OBJ.");
        }
        Model model = new Model(mesh, texture);
        models.put(key, model);
        return model;
    }

    private static String normalize(String path) {
        Objects.requireNonNull(path, "path");
        String normalized = path.trim().replace('\\', '/');
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        if (normalized.isEmpty()) {
            throw new AssetException("La ruta del asset no puede estar vacía");
        }
        return normalized;
    }
}
