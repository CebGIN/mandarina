package demo;

import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;
import mandarina.render.Anchor;
import mandarina.render.UiInsets;
import mandarina.render.UiLayout;

/**
 * Construye el árbol de layout de la demo antes de que
 * {@code UiLayoutModule} lo calcule.
 *
 * <p>Corre en la prioridad 950: el layout se recalcula en 965, la UI captura la
 * entrada en 970 y el HUD dibuja en 990. Así los rectángulos de este frame ya
 * están listos cuando se usan.
 */
@EngineModule(id = "demo-layout", priority = 950, autoInstall = false)
public final class DemoLayout implements FreeStep {

    private UiLayout layout;

    @Override
    public void onStart(EngineServices services) {
        layout = services.require(UiLayout.class, "demo-layout");
    }

    @Override
    public void onFrame(FrameContext frame) {
        layout.clear();

        layout.panel("hud", Anchor.BOTTOM_LEFT, 360, 112, UiInsets.all(12), 16, -16)
                .column("hud.column", 4)
                .slot("hud.title", 20)
                .slot("hud.line1", 18)
                .slot("hud.line2", 18)
                .slot("hud.line3", 18);

        layout.panel("image", Anchor.TOP_RIGHT, 100, 100, UiInsets.NONE, -16, 16)
                .slot("image.slot");

        if (frame.paused()) {
            layout.panel("menu", Anchor.CENTER, 460, 380, UiInsets.all(24))
                    .column("menu.column", 12)
                    .slot("menu.title", 40)
                    .space(8)
                    .slot("menu.continue", 48)
                    .slot("menu.step", 48)
                    .slot("menu.quit", 48)
                    .space(4)
                    .slot("menu.hint", 24);
        }
    }
}
