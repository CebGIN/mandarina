package demo;

import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;
import mandarina.core.Metrics;
import mandarina.ecs.World;
import mandarina.math.Vec4;
import mandarina.render.Anchor;
import mandarina.render.TextureData;
import mandarina.render.Ui;
import mandarina.render.UiLayer;

import java.util.Locale;

/**
 * HUD de ejemplo de la demo, construido con la UI inmediata del motor.
 *
 * <p>No es parte del motor: es un consumidor genérico que muestra panel de
 * métricas, imagen, cruz central y aviso de pausa. Corre en la prioridad 990,
 * después de que {@code UiModule} (970) limpie la UI y antes de
 * {@code Renderer3D} (1000) la dibuje.
 *
 * <p>Usa anclas y offsets relativos a los bordes, así que la composición
 * sobrevive a un redimensionado de la ventana.
 */
@EngineModule(id = "demo-hud", priority = 990, autoInstall = false)
public final class DemoHud implements FreeStep {

    private static final Vec4 PANEL = new Vec4(0.02f, 0.03f, 0.06f, 0.72f);
    private static final Vec4 ACCENT = new Vec4(1.0f, 0.72f, 0.30f, 1f);
    private static final Vec4 TEXT = new Vec4(0.92f, 0.95f, 0.99f, 1f);
    private static final Vec4 MUTED = new Vec4(0.62f, 0.68f, 0.78f, 1f);
    private static final Vec4 SHADE = new Vec4(0.01f, 0.02f, 0.04f, 0.86f);

    private final TextureData icon;
    private Ui ui;
    private Metrics metrics;
    private World world;

    /**
     * @param icon textura que se muestra en la esquina superior derecha
     */
    public DemoHud(TextureData icon) {
        this.icon = icon;
    }

    @Override
    public void onStart(EngineServices services) {
        ui = services.require(Ui.class, "demo-hud");
        metrics = services.require(Metrics.class, "demo-hud");
        world = services.require(World.class, "demo-hud");
    }

    @Override
    public void onFrame(FrameContext frame) {
        Metrics.Snapshot snapshot = metrics.snapshot();

        ui.layer(UiLayer.HUD);
        ui.rect(Anchor.BOTTOM_LEFT, 16, -16, 360, 112, PANEL);
        ui.rect(Anchor.BOTTOM_LEFT, 16, -16, 4, 112, ACCENT);
        ui.text("MANDARINA UI", Anchor.BOTTOM_LEFT, 30, -104, 2.2f, ACCENT);
        ui.text(String.format(Locale.ROOT, "FPS %.0f   FRAME %.2f MS",
                snapshot.fps(), snapshot.lastFrameMillis()), Anchor.BOTTOM_LEFT, 30, -80, 1.6f, TEXT);
        ui.text(String.format(Locale.ROOT, "ENTIDADES %d   MODULOS %d",
                world.entityCount(), snapshot.modules().size()), Anchor.BOTTOM_LEFT, 30, -60, 1.6f, MUTED);
        ui.text(String.format(Locale.ROOT, "ESCALA %.2f   %s",
                frame.timeScale(), frame.paused() ? "PAUSA" : "EN MARCHA"),
                Anchor.BOTTOM_LEFT, 30, -40, 1.6f, MUTED);

        ui.image(icon, Anchor.TOP_RIGHT, -16, 16, 100, 100, new Vec4(1, 1, 1, 0.92f));
        ui.text("EN VIVO", Anchor.TOP_RIGHT, -16, 122, 1.4f, MUTED);

        // Cruz central: dos rectángulos finos.
        ui.rect(Anchor.CENTER, -1, -10, 2, 20, TEXT);
        ui.rect(Anchor.CENTER, -10, -1, 20, 2, TEXT);

        if (frame.paused()) {
            ui.layer(UiLayer.MENU);
            ui.rect(Anchor.CENTER, 0, 0, 380, 108, SHADE);
            ui.rect(Anchor.CENTER, 0, -50, 380, 4, ACCENT);
            ui.text("PAUSA", Anchor.CENTER, 0, -22, 4f, ACCENT);
            ui.text("ESPACIO PARA CONTINUAR", Anchor.CENTER, 0, 26, 1.6f, MUTED);
        }
        ui.layer(UiLayer.DEFAULT);
    }
}
