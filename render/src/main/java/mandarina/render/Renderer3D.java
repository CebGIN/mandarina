package mandarina.render;

import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;
import mandarina.core.Metrics;
import mandarina.ecs.Entity;
import mandarina.ecs.World;
import mandarina.math.Mat4;
import mandarina.math.Transform;
import mandarina.math.Vec3;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Render 3D mínimo: dibuja todos los cubos del {@link World} que tengan
 * {@link Transform} y {@link MeshRenderer}.
 *
 * <p>Está solo en la prioridad 1000, así que el motor lo ejecuta en el hilo
 * del bucle (la regla del tier de una sola pieza). Es además el último módulo
 * libre: la simulación ya terminó y la cámara ya se actualizó. Al final del
 * frame intercambia buffers y limpia la entrada de un solo frame.
 *
 * <p>No crea la ventana: eso lo hace {@link WindowModule} en la prioridad 0.
 * Esa separación permite probar el bucle sin OpenGL y deja claro que el render
 * es una pieza instalable, no el centro del motor.
 */
@EngineModule(id = "render", priority = 1000, autoInstall = false)
public final class Renderer3D implements FreeStep {

    private static final String VERTEX_SHADER = """
            #version 330 core
            layout(location = 0) in vec3 aPosition;
            layout(location = 1) in vec3 aNormal;

            uniform mat4 uModel;
            uniform mat4 uView;
            uniform mat4 uProjection;

            out vec3 vNormal;
            out vec3 vWorldPosition;

            void main() {
                vec4 world = uModel * vec4(aPosition, 1.0);
                vWorldPosition = world.xyz;
                vNormal = mat3(uModel) * aNormal;
                gl_Position = uProjection * uView * world;
            }
            """;

    private static final String FRAGMENT_SHADER = """
            #version 330 core
            in vec3 vNormal;
            in vec3 vWorldPosition;

            uniform vec3 uColor;
            uniform vec3 uLightDirection;

            out vec4 fragColor;

            void main() {
                vec3 normal = normalize(vNormal);
                float diffuse = max(dot(normal, normalize(-uLightDirection)), 0.0);
                float ambient = 0.28;
                vec3 color = uColor * (ambient + 0.72 * diffuse);
                fragColor = vec4(color, 1.0);
            }
            """;

    private Window window;
    private Camera camera;
    private World world;
    private Metrics metrics;
    private ShaderProgram shader;
    private Mesh cube;
    private TextOverlay overlay;
    private double titleTimer;

    @Override
    public void onStart(EngineServices services) {
        window = services.require(Window.class, "render");
        camera = services.require(Camera.class, "render");
        world = services.require(World.class, "render");
        metrics = services.require(Metrics.class, "render");

        shader = new ShaderProgram(VERTEX_SHADER, FRAGMENT_SHADER);
        cube = Mesh.cube();
        overlay = new TextOverlay();

        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glClearColor(0.045f, 0.055f, 0.085f, 1.0f);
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

        for (Entity entity : world.query(Transform.class, MeshRenderer.class)) {
            Transform transform = world.require(entity, Transform.class);
            MeshRenderer renderer = world.require(entity, MeshRenderer.class);
            shader.set("uModel", transform.toMatrix());
            shader.set("uColor", renderer.color());
            cube.draw();
        }

        Metrics.Snapshot snapshot = metrics.snapshot();
        overlay.draw(width, height, overlayLines(snapshot, frame));

        titleTimer += frame.frameDeltaSeconds();
        if (titleTimer >= 0.4) {
            titleTimer = 0;
            window.setTitle(String.format(Locale.ROOT,
                    "Mandarina | %.0f FPS | frame %.2f ms | %d entidades",
                    snapshot.fps(), snapshot.lastFrameMillis(), world.entityCount()));
        }

        window.endFrame();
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
        if (overlay != null) {
            overlay.close();
            overlay = null;
        }
        if (cube != null) {
            cube.close();
            cube = null;
        }
        if (shader != null) {
            shader.close();
            shader = null;
        }
    }
}
