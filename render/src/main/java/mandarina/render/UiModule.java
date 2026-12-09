package mandarina.render;

import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;

/**
 * Publica el servicio {@link Ui} y lo limpia al principio de cada frame libre.
 *
 * <p>Va en la prioridad 970: después de la simulación, la entrada y los
 * controles, y antes de los módulos que construyen el HUD (990) y del renderer
 * (1000). Así cada frame empieza con la UI vacía y los elementos se acumulan en
 * orden antes de dibujarse.
 *
 * <pre>{@code
 * engine.install(new UiModule());
 * }</pre>
 *
 * <p>Es opt-in: si no se instala, {@link Renderer3D} dibuja el mundo sin UI.
 */
@EngineModule(id = "ui", priority = 970, autoInstall = false)
public final class UiModule implements FreeStep {

    private Ui ui;

    @Override
    public void onStart(EngineServices services) {
        ui = new Ui();
        services.register(Ui.class, ui);
    }

    @Override
    public void onFrame(FrameContext frame) {
        if (ui != null) {
            ui.clear();
        }
    }
}
