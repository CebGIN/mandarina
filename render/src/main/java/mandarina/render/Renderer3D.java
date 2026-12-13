package mandarina.render;

import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;
import mandarina.core.Metrics;
import mandarina.ecs.Entity;
import mandarina.ecs.World;
import mandarina.ecs.WorldMatrices;
import mandarina.math.Mat4;
import mandarina.math.Vec3;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Render 3D: dibuja los modelos del {@link World} que tengan un componente
 * espacial ({@code MatrixTransform} o {@code Transform}) y {@link MeshRenderer}.
 *
 * <p>Los {@link Model} son datos de CPU y se pueden compartir. El renderer
 * mantiene una caché de {@link Mesh} y {@link Texture} por identidad, las sube
 * a GPU una sola vez y las cierra al apagarse. En {@code onStart} precarga los
 * modelos que ya existen en el mundo; si una entidad nueva aparece en caliente,
 * su modelo se sube la primera vez que se dibuja.
 *
 * <p>Está solo en la prioridad 1000, así que corre en el hilo del bucle y el
 * contexto OpenGL nunca sale del hilo principal.
 *
 * <p>Si el servicio {@link Ui} está publicado (por {@link UiModule}), dibuja la
 * UI después de los sprites y antes del overlay de métricas. La UI es opcional:
 * sin {@code UiModule} el renderer funciona igual. El overlay de depuración y
 * la actualización del título con FPS se pueden desactivar con
 * {@link #Renderer3D(boolean)}.
 */
@EngineModule(id = "render", priority = 1000, autoInstall = false)
public final class Renderer3D implements FreeStep {

    private static final String VERTEX_SHADER = """
            #version 330 core
            layout(location = 0) in vec3 aPosition;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec2 aTexCoord;

            uniform mat4 uModel;
            uniform mat4 uView;
            uniform mat4 uProjection;

            out vec3 vNormal;
            out vec2 vTexCoord;

            void main() {
                vec4 world = uModel * vec4(aPosition, 1.0);
                vNormal = mat3(uModel) * aNormal;
                vTexCoord = aTexCoord;
                gl_Position = uProjection * uView * world;
            }
            """;

    private static final String FRAGMENT_SHADER = """
            #version 330 core
            in vec3 vNormal;
            in vec2 vTexCoord;

            uniform sampler2D uTexture;
            uniform vec3 uTint;
            uniform vec3 uLightDirection;

            out vec4 fragColor;

            void main() {
                vec4 texel = texture(uTexture, vTexCoord);
                if (texel.a < 0.5) {
                    discard;
                }
                vec3 normal = normalize(vNormal);
                float diffuse = max(dot(normal, normalize(-uLightDirection)), 0.0);
                float ambient = 0.28;
                vec3 base = uTint * texel.rgb;
                fragColor = vec4(base * (ambient + 0.72 * diffuse), 1.0);
            }
            """;

    private final Map<MeshData, Mesh> meshes = new IdentityHashMap<>();
    private final Map<TextureData, Texture> textures = new IdentityHashMap<>();
    private final boolean debugOverlay;

    private Window window;
    private Camera camera;
    private World world;
    private Metrics metrics;
    private ShaderProgram shader;
    private Texture whiteTexture;
    private TextOverlay overlay;
    private SpritePass spritePass;
    private Ui ui;
    private UiRenderer uiRenderer;
    private double titleTimer;

    /**
     * Renderer con overlay de depuración y título de métricas.
     */
    public Renderer3D() {
        this(true);
    }

    /**
     * @param debugOverlay {@code true} para dibujar el overlay de métricas y
     *                     actualizar el título con FPS y entidades
     */
    public Renderer3D(boolean debugOverlay) {
        this.debugOverlay = debugOverlay;
    }

    @Override
    public void onStart(EngineServices services) {
        window = services.require(Window.class, "render");
        camera = services.require(Camera.class, "render");
        world = services.require(World.class, "render");
        metrics = services.require(Metrics.class, "render");

        shader = new ShaderProgram(VERTEX_SHADER, FRAGMENT_SHADER);
        whiteTexture = new Texture(TextureData.solid(1, 1, Vec3.ONE));
        overlay = debugOverlay ? new TextOverlay() : null;
        spritePass = new SpritePass(this::textureFor);
        ui = services.find(Ui.class).orElse(null);
        if (ui != null) {
            uiRenderer = new UiRenderer(this::textureFor);
        }

        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glClearColor(0.045f, 0.055f, 0.085f, 1.0f);

        preloadModels();
        preloadSprites();
    }

    @Override
    public void onFrame(FrameContext frame) {
        int width = window.width();
        int height = window.height();
        if (width <= 0 || height <= 0) {
            window.endFrame();
            return;
        }

        GL11.glViewport(0, 0, width, height);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);

        float aspect = (float) width / height;
        Mat4 projection = camera.projection(aspect);
        Mat4 view = camera.view();

        shader.use();
        shader.set("uProjection", projection);
        shader.set("uView", view);
        shader.set("uLightDirection", new Vec3(0.35f, -1.0f, -0.25f).normalize());
        shader.set("uTexture", 0);

        for (Entity entity : world.query(MeshRenderer.class)) {
            Mat4 model = WorldMatrices.interpolatedMatrix(world, entity, (float) frame.alpha());
            if (model == null) {
                continue;
            }
            MeshRenderer renderer = world.require(entity, MeshRenderer.class);
            Mesh mesh = meshFor(renderer.model().mesh());
            Texture texture = textureFor(renderer.model().texture());

            texture.bind(0);
            shader.set("uModel", model);
            shader.set("uTint", renderer.tint());
            mesh.draw();
        }

        spritePass.draw(world, camera, projection, view, (float) frame.alpha());

        if (uiRenderer != null) {
            uiRenderer.draw(ui, width, height);
        }

        if (debugOverlay) {
            Metrics.Snapshot snapshot = metrics.snapshot();
            overlay.draw(width, height, overlayLines(snapshot, frame));

            titleTimer += frame.frameDeltaSeconds();
            if (titleTimer >= 0.4) {
                titleTimer = 0;
                window.setTitle(String.format(Locale.ROOT,
                        "Mandarina | %.0f FPS | frame %.2f ms | %d entidades",
                        snapshot.fps(), snapshot.lastFrameMillis(), world.entityCount()));
            }
        }

        window.endFrame();
    }

    private void preloadModels() {
        for (Entity entity : world.query(MeshRenderer.class)) {
            MeshRenderer renderer = world.require(entity, MeshRenderer.class);
            meshFor(renderer.model().mesh());
            textureFor(renderer.model().texture());
        }
    }

    private void preloadSprites() {
        for (Entity entity : world.query(Sprite.class)) {
            textureFor(world.require(entity, Sprite.class).texture());
        }
        for (Entity entity : world.query(SpriteAnimation.class)) {
            for (TextureData frame : world.require(entity, SpriteAnimation.class).frames()) {
                textureFor(frame);
            }
        }
    }

    private Mesh meshFor(MeshData data) {
        return meshes.computeIfAbsent(data, Mesh::new);
    }

    private Texture textureFor(TextureData data) {
        return data == null ? whiteTexture : textures.computeIfAbsent(data, Texture::new);
    }

    private List<String> overlayLines(Metrics.Snapshot snapshot, FrameContext frame) {
        List<String> lines = new ArrayList<>(8);
        lines.add("MANDARINA");
        lines.add(String.format(Locale.ROOT, "FPS %.0f", snapshot.fps()));
        lines.add(String.format(Locale.ROOT, "FRAME %.2f MS", snapshot.lastFrameMillis()));
        lines.add(String.format(Locale.ROOT, "PASOS %d", snapshot.lastSteps()));
        lines.add(String.format(Locale.ROOT, "ENTIDADES %d", world.entityCount()));
        lines.add(String.format(Locale.ROOT, "MODULOS %d", snapshot.modules().size()));
        lines.add(String.format(Locale.ROOT, "ESCALA %.2f", frame.timeScale()));
        lines.add(frame.paused() ? "PAUSA SI" : "PAUSA NO");
        return lines;
    }

    @Override
    public void onStop() {
        if (uiRenderer != null) {
            uiRenderer.close();
            uiRenderer = null;
        }
        ui = null;
        if (spritePass != null) {
            spritePass.close();
            spritePass = null;
        }
        for (Mesh mesh : meshes.values()) {
            mesh.close();
        }
        meshes.clear();
        for (Texture texture : textures.values()) {
            texture.close();
        }
        textures.clear();
        if (whiteTexture != null) {
            whiteTexture.close();
            whiteTexture = null;
        }
        if (overlay != null) {
            overlay.close();
            overlay = null;
        }
        if (shader != null) {
            shader.close();
            shader = null;
        }
    }
}
