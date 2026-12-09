package mandarina.render;

import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;

/**
 * Recalcula el árbol de {@link UiLayout} cada frame libre.
 *
 * <p>Va en la prioridad 965: después de que el consumidor actualice el árbol y
 * antes de que {@link UiModule} (970) capture la entrada y de que los módulos
 * de HUD/menú (990) dibujen. Es cálculo puro de geometría, sin OpenGL.
 */
@EngineModule(id = "ui-layout", priority = 965, autoInstall = false)
public final class UiLayoutModule implements FreeStep {

    private UiLayout layout;
    private Window window;

    @Override
    public void onStart(EngineServices services) {
        Window required = services.require(Window.class, "ui-layout");
        window = required;
        UiLayout existing = services.find(UiLayout.class).orElse(null);
        if (existing == null) {
            layout = new UiLayout();
            services.register(UiLayout.class, layout);
        } else {
            layout = existing;
        }
    }

    @Override
    public void onFrame(FrameContext frame) {
        if (layout == null || window == null) {
            return;
        }
        layout.compute(window.width(), window.height());
    }
}
