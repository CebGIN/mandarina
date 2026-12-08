package demo;

import demo.systems.SpinSystem;
import mandarina.core.EngineControl;
import mandarina.core.EngineLog;
import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;
import mandarina.render.Window;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/**
 * Controles de la demo:
 *
 * <ul>
 *   <li>Espacio: pausa/reanuda la simulación.</li>
 *   <li>Punto: avanza un paso fijo mientras está en pausa.</li>
 *   <li>+ / -: cambia la escala de tiempo; 0 la vuelve a 1.</li>
 *   <li>R: añade o quita {@link SpinSystem} en caliente.</li>
 *   <li>Esc o Q: cierra.</li>
 * </ul>
 */
@EngineModule(id = "controls", priority = 950, autoInstall = false)
public final class DemoControls implements FreeStep {

    private Window window;
    private EngineControl control;

    @Override
    public void onStart(EngineServices services) {
        window = services.require(Window.class, "controls");
        control = services.require(EngineControl.class, "controls");
        EngineLog.info("demo", "controles: espacio=pausa, .=paso, +/-=escala, R=giro en caliente, Esc=salir");
    }

    @Override
    public void onFrame(FrameContext frame) {
        if (window.wasKeyPressed(GLFW.GLFW_KEY_SPACE)) {
            control.togglePause();
            EngineLog.info("demo", control.isPaused() ? "simulación en pausa" : "simulación reanudada");
        }
        if (window.wasKeyPressed(GLFW.GLFW_KEY_PERIOD)) {
            control.stepOnce();
            EngineLog.info("demo", "un paso fijo");
        }
        if (window.wasKeyPressed(GLFW.GLFW_KEY_EQUAL)
                || window.wasKeyPressed(GLFW.GLFW_KEY_KP_ADD)) {
            setScale(control.timeScale() * 1.25);
        }
        if (window.wasKeyPressed(GLFW.GLFW_KEY_MINUS)
                || window.wasKeyPressed(GLFW.GLFW_KEY_KP_SUBTRACT)) {
            setScale(control.timeScale() / 1.25);
        }
        if (window.wasKeyPressed(GLFW.GLFW_KEY_0)) {
            setScale(1.0);
        }
        if (window.wasKeyPressed(GLFW.GLFW_KEY_R)) {
            toggleSpin();
        }
        if (window.wasKeyPressed(GLFW.GLFW_KEY_ESCAPE)
                || window.wasKeyPressed(GLFW.GLFW_KEY_Q)) {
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
