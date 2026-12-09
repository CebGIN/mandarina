package mandarina.render;

import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;
import mandarina.input.Input;
import mandarina.input.Key;
import mandarina.input.MouseButton;

/**
 * Publica el servicio {@link Ui} y lo prepara al principio de cada frame libre.
 *
 * <p>Va en la prioridad 970: después de la simulación, la entrada y los
 * controles, y antes de los módulos que construyen el HUD (990) y del renderer
 * (1000). Así cada frame empieza con la UI vacía y los elementos se acumulan en
 * orden antes de dibujarse.
 *
 * <p>Si existe el servicio {@code Input}, construye la instantánea
 * {@link UiInput} para hover, foco y clics. Si no existe, la UI sigue siendo
 * solo visual.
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
    private Input input;

    @Override
    public void onStart(EngineServices services) {
        ui = new Ui();
        services.register(Ui.class, ui);
        input = services.find(Input.class).orElse(null);
    }

    @Override
    public void onFrame(FrameContext frame) {
        if (ui != null) {
            ui.beginFrame(snapshot(input));
        }
    }

    private static UiInput snapshot(Input input) {
        if (input == null) {
            return UiInput.NONE;
        }
        return new UiInput(
                input.mouseX(), input.mouseY(),
                input.isMouseDown(MouseButton.LEFT),
                input.wasMousePressed(MouseButton.LEFT),
                input.wasMouseReleased(MouseButton.LEFT),
                input.wasKeyPressed(Key.LEFT),
                input.wasKeyPressed(Key.RIGHT),
                input.wasKeyPressed(Key.UP),
                input.wasKeyPressed(Key.DOWN),
                input.wasKeyPressed(Key.TAB),
                input.isKeyDown(Key.LEFT_SHIFT) || input.isKeyDown(Key.RIGHT_SHIFT),
                input.wasKeyPressed(Key.ENTER),
                input.wasKeyPressed(Key.SPACE),
                input.isCursorCaptured()
        );
    }
}
