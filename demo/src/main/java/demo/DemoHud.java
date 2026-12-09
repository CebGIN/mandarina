package demo;

import mandarina.core.EngineControl;
import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;
import mandarina.core.Metrics;
import mandarina.ecs.World;
import mandarina.input.Input;
import mandarina.math.Vec4;
import mandarina.render.Anchor;
import mandarina.render.TextureData;
import mandarina.render.Ui;
import mandarina.render.UiId;
import mandarina.render.UiLayer;
import mandarina.render.UiLayout;
import mandarina.render.UiRect;
import mandarina.render.UiStyle;

import java.util.Locale;

/**
 * HUD y menú de pausa de la demo, construidos con la UI interactiva.
 *
 * <p>No es parte del motor: muestra panel de métricas, imagen, cruz central y un
 * menú modal con botones navegables por ratón o teclado. Los rectángulos vienen
 * de {@link UiLayout}, que se recalcula en el bucle antes de este módulo.
 */
@EngineModule(id = "demo-hud", priority = 990, autoInstall = false)
public final class DemoHud implements FreeStep {

    private static final UiId CONTINUE = UiId.of("menu.continue");
    private static final UiId STEP = UiId.of("menu.step");
    private static final UiId QUIT = UiId.of("menu.quit");

    private static final Vec4 ACCENT = new Vec4(1.0f, 0.72f, 0.30f, 1f);
    private static final Vec4 TEXT = new Vec4(0.92f, 0.95f, 0.99f, 1f);
    private static final Vec4 MUTED = new Vec4(0.62f, 0.68f, 0.78f, 1f);

    private final TextureData icon;
    private final UiStyle style = UiStyle.defaults();

    private Ui ui;
    private UiLayout layout;
    private Metrics metrics;
    private World world;
    private EngineControl control;
    private Input input;
    private boolean pausedLastFrame;

    /**
     * @param icon textura que se muestra en la esquina superior derecha
     */
    public DemoHud(TextureData icon) {
        this.icon = icon;
    }

    @Override
    public void onStart(EngineServices services) {
        ui = services.require(Ui.class, "demo-hud");
        layout = services.require(UiLayout.class, "demo-hud");
        metrics = services.require(Metrics.class, "demo-hud");
        world = services.require(World.class, "demo-hud");
        control = services.require(EngineControl.class, "demo-hud");
        input = services.require(Input.class, "demo-hud");
    }

    @Override
    public void onFrame(FrameContext frame) {
        boolean paused = frame.paused();
        if (paused && !pausedLastFrame) {
            ui.focus(CONTINUE);
            if (input.isCursorCaptured()) {
                input.setCursorCaptured(false);
            }
        } else if (!paused && pausedLastFrame) {
            ui.clearFocus();
        }
        pausedLastFrame = paused;

        drawHud();
        drawCrosshair();
        if (paused) {
            drawPauseMenu();
        }
        ui.layer(UiLayer.DEFAULT);
    }

    private void drawHud() {
        ui.layer(UiLayer.HUD);
        UiRect hud = layout.rect("hud");
        ui.panel(hud, style);
        ui.rect(hud.x(), hud.y(), 4, hud.height(), ACCENT);

        UiRect title = layout.rect("hud.title");
        UiRect line1 = layout.rect("hud.line1");
        UiRect line2 = layout.rect("hud.line2");
        UiRect line3 = layout.rect("hud.line3");

        ui.text("MANDARINA UI", title.x(), title.y(), 2.2f, ACCENT);

        Metrics.Snapshot snapshot = metrics.snapshot();
        ui.text(String.format(Locale.ROOT, "FPS %.0f   FRAME %.2f MS",
                snapshot.fps(), snapshot.lastFrameMillis()), line1.x(), line1.y(), 1.6f, TEXT);
        ui.text(String.format(Locale.ROOT, "ENTIDADES %d   MODULOS %d",
                world.entityCount(), snapshot.modules().size()), line2.x(), line2.y(), 1.6f, MUTED);
        ui.text(String.format(Locale.ROOT, "ESCALA %.2f   %s",
                control.timeScale(), control.isPaused() ? "PAUSA" : "EN MARCHA"),
                line3.x(), line3.y(), 1.6f, MUTED);

        UiRect image = layout.rect("image.slot");
        ui.image(icon, image.x(), image.y(), image.width(), image.height(),
                new Vec4(1, 1, 1, 0.92f));
        ui.text("EN VIVO", Anchor.TOP_RIGHT, -16, 122, 1.4f, MUTED);
    }

    private void drawCrosshair() {
        ui.rect(Anchor.CENTER, -1, -10, 2, 20, TEXT);
        ui.rect(Anchor.CENTER, -10, -1, 20, 2, TEXT);
    }

    private void drawPauseMenu() {
        ui.layer(UiLayer.MENU);
        ui.modal(true);
        UiRect menu = layout.rect("menu");
        ui.panel(menu, style);
        ui.rect(menu.x(), menu.y(), menu.width(), 4, ACCENT);
        ui.textCentered("PAUSA", layout.rect("menu.title"), 3.2f, ACCENT);

        if (ui.button(CONTINUE, layout.rect("menu.continue"), "CONTINUAR", style, true)) {
            control.resume();
        }
        if (ui.button(STEP, layout.rect("menu.step"), "PASO", style, true)) {
            control.stepOnce();
        }
        if (ui.button(QUIT, layout.rect("menu.quit"), "SALIR", style, true)) {
            control.requestShutdown();
        }
        ui.textCentered("TAB/ENTER O RATON", layout.rect("menu.hint"), 1.4f, MUTED);
    }
}
