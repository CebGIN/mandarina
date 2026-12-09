package demo;

import demo.systems.SpinSystem;
import mandarina.core.EngineControl;
import mandarina.core.EngineLog;
import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;
import mandarina.input.Input;

import java.util.Locale;

/**
 * Controles de la demo, consultados por acción y no por código de tecla:
 *
 * <ul>
 *   <li>{@code pause}: pausa/reanuda la simulación.</li>
 *   <li>{@code step}: avanza un paso fijo mientras está en pausa.</li>
 *   <li>{@code scale.up} / {@code scale.down}: cambia la escala de tiempo.</li>
 *   <li>{@code scale.reset}: vuelve a 1.</li>
 *   <li>{@code toggle.spin}: añade o quita {@link SpinSystem} en caliente.</li>
 *   <li>{@code quit}: cierra.</li>
 * </ul>
 *
 * <p>El mapa de acciones se define en {@code DemoMain}; aquí solo se consume el
 * servicio {@link Input}.
 */
@EngineModule(id = "controls", priority = 950, autoInstall = false)
public final class DemoControls implements FreeStep {

    private Input input;
    private EngineControl control;

    @Override
    public void onStart(EngineServices services) {
        input = services.require(Input.class, "controls");
        control = services.require(EngineControl.class, "controls");
        EngineLog.info("demo", "controles: espacio=pausa, .=paso, +/-=escala, R=giro en caliente, C=cámara, Esc=salir");
    }

    @Override
    public void onFrame(FrameContext frame) {
        if (input.wasPressed("pause")) {
            control.togglePause();
            EngineLog.info("demo", control.isPaused() ? "simulación en pausa" : "simulación reanudada");
        }
        if (input.wasPressed("step")) {
            control.stepOnce();
            EngineLog.info("demo", "un paso fijo");
        }
        if (input.wasPressed("scale.up")) {
            setScale(control.timeScale() * 1.25);
        }
        if (input.wasPressed("scale.down")) {
            setScale(control.timeScale() / 1.25);
        }
        if (input.wasPressed("scale.reset")) {
            setScale(1.0);
        }
        if (input.wasPressed("toggle.spin")) {
            toggleSpin();
        }
        if (input.wasPressed("quit")) {
            control.requestShutdown();
        }
    }

    private void setScale(double scale) {
        double clamped = Math.max(0.1, Math.min(8.0, scale));
        control.timeScale(clamped);
        EngineLog.info("demo", String.format(Locale.ROOT, "escala de tiempo %.2f", clamped));
    }

    private void toggleSpin() {
        if (control.hasModule("spin")) {
            control.remove("spin");
            EngineLog.info("demo", "SpinSystem quitado en caliente");
        } else {
            control.add(new SpinSystem());
            EngineLog.info("demo", "SpinSystem añadido en caliente");
        }
    }
}
