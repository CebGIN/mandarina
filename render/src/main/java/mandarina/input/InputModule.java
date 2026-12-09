package mandarina.input;

import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;
import mandarina.render.Window;

import java.util.Objects;

/**
 * Publica el servicio {@link Input} a partir de la ventana y un
 * {@link InputMap}.
 *
 * <p>Va en la prioridad 800: después de que {@code WindowModule} (0) haya
 * creado la ventana y antes de la cámara (900) y los controles (950). No hace
 * trabajo por frame; existe para registrar el servicio en el momento correcto
 * y mantener el mismo ciclo de vida que el resto de piezas.
 *
 * <pre>{@code
 * InputMap map = InputMap.builder()
 *         .bind("forward", Key.W)
 *         .bind("jump", Key.SPACE)
 *         .build();
 * engine.install(new InputModule(map));
 * }</pre>
 */
@EngineModule(id = "input", priority = 800, autoInstall = false)
public final class InputModule implements FreeStep {

    private final InputMap map;

    /** Crea un módulo sin acciones; útil para pruebas o para registrar más tarde. */
    public InputModule() {
        this(InputMap.empty());
    }

    /**
     * @param map acciones que se publicarán en el servicio {@link Input}
     */
    public InputModule(InputMap map) {
        this.map = Objects.requireNonNull(map, "map");
    }

    @Override
    public void onStart(EngineServices services) {
        Window window = services.require(Window.class, "input");
        services.register(Input.class, new Input(window, map));
    }

    @Override
    public void onFrame(FrameContext frame) {
        // La ventana acumula el estado; Input solo lo consulta.
    }
}
