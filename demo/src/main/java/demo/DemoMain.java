package demo;

import demo.systems.Orbit;
import demo.registry.MandarinaRegistry;
import mandarina.core.Cadence;
import mandarina.core.CommandLine;
import mandarina.core.ConfigurationException;
import mandarina.core.Engine;
import mandarina.core.EngineConfig;
import mandarina.core.EngineLog;
import mandarina.core.ModuleInfo;
import mandarina.ecs.Entity;
import mandarina.ecs.InterpolationSystem;
import mandarina.ecs.World;
import mandarina.input.InputMap;
import mandarina.input.InputModule;
import mandarina.input.Key;
import mandarina.math.Transform;
import mandarina.math.Vec3;
import mandarina.render.AssetException;
import mandarina.render.Assets;
import mandarina.render.BillboardMode;
import mandarina.render.Camera;
import mandarina.render.FirstPersonCameraController;
import mandarina.render.MeshRenderer;
import mandarina.render.Model;
import mandarina.render.OrbitCameraController;
import mandarina.render.Renderer3D;
import mandarina.render.Sprite;
import mandarina.render.SpriteAnimation;
import mandarina.render.SpriteAnimationSystem;
import mandarina.render.TextureData;
import mandarina.render.UiLayout;
import mandarina.render.UiLayoutModule;
import mandarina.render.UiModule;
import mandarina.render.WindowModule;

import java.util.List;
import java.util.Locale;

/**
 * Demo de Mandarina: cubos orbitando, cámara orbital, pausa, escala de tiempo,
 * paso manual, métricas y un sistema que entra y sale en caliente.
 *
 * <p>El objetivo no es lucir un motor 3D grande, sino demostrar el bucle: la
 * simulación corre a paso fijo, el render va libre, y las piezas se pueden
 * intercambiar sin tocar el núcleo.
 */
public final class DemoMain {

    private static final int CUBES = 42;
    private static final int CRATES = 6;
    private static final int SPRITES = 8;
    private static final String CRATE_OBJ = "assets/models/crate.obj";
    private static final String CRATE_TEXTURE = "assets/textures/checker.png";

    private DemoMain() {
    }

    public static void main(String[] args) {
        try {
            run(args);
        } catch (ConfigurationException e) {
            EngineLog.error("demo", e.getMessage());
            System.exit(2);
        } catch (AssetException e) {
            EngineLog.error("demo", e.getMessage());
            System.exit(2);
        } catch (RuntimeException e) {
            EngineLog.error("demo", "fallo inesperado", e);
            System.exit(1);
        }
    }

    private static void run(String[] args) {
        EngineConfig base = EngineConfig.builder()
                .window(1280, 720)
                .vsync(true)
                .build();

        CommandLine.Options options = CommandLine.parse(args, base);
        if (options.help()) {
            System.out.print(CommandLine.help());
            return;
        }

        EngineConfig config = options.config();
        Engine engine = new Engine(config);
        engine.services().register(Camera.class, new Camera());
        engine.services().register(UiLayout.class, new UiLayout());
        engine.install(new SpriteAnimationSystem());

        Assets assets = new Assets();
        Model crate = assets.model(CRATE_OBJ, CRATE_TEXTURE);
        TextureData checker = assets.texture(CRATE_TEXTURE);
        List<TextureData> pulse = SpriteTextures.pulseFrames();

        if (!config.headless()) {
            InputMap inputMap = InputMap.builder()
                    .bind("pause", Key.SPACE)
                    .bind("step", Key.PERIOD)
                    .bind("scale.up", Key.EQUAL, Key.KP_ADD)
                    .bind("scale.down", Key.MINUS, Key.KP_SUBTRACT)
                    .bind("scale.reset", Key.DIGIT_0)
                    .bind("toggle.spin", Key.R)
                    .bind("camera.toggle", Key.C)
                    .bind("forward", Key.W, Key.UP)
                    .bind("back", Key.S, Key.DOWN)
                    .bind("left", Key.A, Key.LEFT)
                    .bind("right", Key.D, Key.RIGHT)
                    .bind("quit", Key.ESCAPE, Key.Q)
                    .build();

            OrbitCameraController orbit = new OrbitCameraController().setDistance(16);
            FirstPersonCameraController firstPerson = new FirstPersonCameraController()
                    .setMoveSpeed(4)
                    .setEnabled(false);

            engine.install(new InterpolationSystem());
            engine.install(new WindowModule(config.windowWidth(), config.windowHeight(), config.vsync()));
            engine.install(new InputModule(inputMap));
            engine.install(orbit);
            engine.install(firstPerson);
            engine.install(new DemoCameraMode(orbit, firstPerson));
            engine.install(new DemoControls());
            engine.install(new DemoLayout());
            engine.install(new UiLayoutModule());
            engine.install(new UiModule());
            engine.install(new DemoHud(checker));
            engine.install(new Renderer3D());
        } else {
            engine.install(new MetricsLogger());
        }

        // Registro generado en compilación por mandarina-processor. Instala
        // OrbitSystem sin escanear el classpath.
        MandarinaRegistry.install(engine);

        if (options.list()) {
            engine.validateConfiguration();
            printModules(engine.listModules());
            return;
        }

        populate(engine.world(), crate, checker, pulse);
        EngineLog.info("demo", "mundo con " + engine.world().entityCount() + " entidades; "
                + (config.headless() ? "modo headless" : "ventana " + config.windowWidth() + "x" + config.windowHeight()));

        long frames = engine.run();
        EngineLog.info("demo", "terminado tras " + frames + " frames");
    }

    private static void populate(World world, Model crate, TextureData checker, List<TextureData> pulse) {
        Vec3[] palette = {
                new Vec3(0.95f, 0.45f, 0.35f),
                new Vec3(0.95f, 0.72f, 0.30f),
                new Vec3(0.45f, 0.85f, 0.55f),
                new Vec3(0.35f, 0.70f, 0.95f),
                new Vec3(0.68f, 0.50f, 0.95f),
                new Vec3(0.95f, 0.55f, 0.80f)
        };

        for (int i = 0; i < CUBES; i++) {
            Entity entity = world.create();
            float phase = (float) (i * 2.399963);
            float radius = 2.4f + (i % 9) * 0.62f;
            float height = ((i % 5) - 2) * 0.75f;
            float speed = 0.22f + (i % 6) * 0.055f;
            float size = 0.35f + (i % 4) * 0.07f;

            Vec3 position = new Vec3(
                    (float) Math.cos(phase) * radius,
                    height,
                    (float) Math.sin(phase) * radius
            );
            world.add(entity, new Transform(position, new Vec3(0, phase, 0), new Vec3(size, size, size)));
            world.add(entity, new MeshRenderer(palette[i % palette.length]));
            world.add(entity, new Orbit(radius, speed, phase, height));
        }

        // Modelos texturizados: la misma malla y textura se comparten entre
        // todas las entidades; el renderer sube una sola Mesh y una sola Texture.
        for (int i = 0; i < CRATES; i++) {
            Entity entity = world.create();
            float phase = (float) (i * 2.1 + 0.4);
            float radius = 5.4f + (i % 3) * 0.75f;
            float height = ((i % 3) - 1) * 0.9f;

            Vec3 position = new Vec3(
                    (float) Math.cos(phase) * radius,
                    height,
                    (float) Math.sin(phase) * radius
            );
            world.add(entity, new Transform(position, new Vec3(0, phase, 0), new Vec3(1.15f, 1.15f, 1.15f)));
            world.add(entity, new MeshRenderer(crate, Vec3.ONE));
            world.add(entity, new Orbit(radius, 0.34f + i * 0.045f, phase, height));
        }

        // Sprites animados: cada entidad tiene su propia animación, pero todas
        // comparten la lista de fotogramas y las texturas CPU.
        for (int i = 0; i < SPRITES; i++) {
            Entity entity = world.create();
            float phase = (float) (i * 2.399963 + 0.8);
            float radius = 7.2f + (i % 3) * 0.8f;
            float height = ((i % 4) - 1.5f) * 0.9f;

            Vec3 position = new Vec3(
                    (float) Math.cos(phase) * radius,
                    height,
                    (float) Math.sin(phase) * radius
            );
            world.add(entity, new Transform(position));
            world.add(entity, new Sprite(pulse.get(0), 1.35f, 1.35f, Vec3.ONE, 1,
                    BillboardMode.FACING_CAMERA));
            world.add(entity, new SpriteAnimation(pulse, 8f + i * 0.4f, true));
            world.add(entity, new Orbit(radius, 0.20f + i * 0.02f, phase, height));
        }

        // Un sprite cilíndrico estático con la textura del cajón: se mantiene
        // vertical aunque la cámara suba o baje.
        Entity sign = world.create();
        world.add(sign, new Transform(new Vec3(0, 4.8f, 0)));
        world.add(sign, new Sprite(checker, 3.2f, 1.6f, Vec3.ONE, 0,
                BillboardMode.CYLINDRICAL));
    }

    private static void printModules(List<ModuleInfo> modules) {
        System.out.println("Módulos instalados:");
        for (ModuleInfo module : modules) {
            System.out.printf(Locale.ROOT, "  %-14s prioridad=%4d  %-5s  %s%n",
                    module.id(), module.priority(),
                    module.cadence() == Cadence.FIXED ? "fijo" : "libre",
                    module.enabled() ? "activo" : "desactivado");
        }
        System.out.println("Total: " + modules.size());
    }
}
