package demo;

import mandarina.core.EngineLog;
import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;
import mandarina.input.Input;
import mandarina.render.FirstPersonCameraController;
import mandarina.render.OrbitCameraController;

import java.util.Objects;

/**
 * Alterna entre cámara orbital y primera persona con la acción
 * {@code camera.toggle} (tecla C en la demo).
 *
 * <p>Los dos controladores están instalados a la vez; este módulo decide cuál
 * escribe en la {@link mandarina.render.Camera}. Al entrar en primera persona
 * sincroniza la pose con la vista orbital y captura el cursor; al volver,
 * libera el cursor.
 */
@EngineModule(id = "camera-mode", priority = 890, autoInstall = false)
public final class DemoCameraMode implements FreeStep {

    private final OrbitCameraController orbit;
    private final FirstPersonCameraController firstPerson;

    private Input input;
    private boolean firstPersonMode;

    /**
     * @param orbit       controlador orbital
     * @param firstPerson controlador en primera persona
     */
    public DemoCameraMode(OrbitCameraController orbit, FirstPersonCameraController firstPerson) {
        this.orbit = Objects.requireNonNull(orbit, "orbit");
        this.firstPerson = Objects.requireNonNull(firstPerson, "firstPerson");
    }

    @Override
    public void onStart(EngineServices services) {
        input = services.require(Input.class, "camera-mode");
        setMode(false);
        EngineLog.info("demo", "C alterna cámara orbital / primera persona; Esc cierra");
    }

    @Override
    public void onFrame(FrameContext frame) {
        if (input.wasPressed("camera.toggle")) {
            setMode(!firstPersonMode);
        }
    }

    private void setMode(boolean firstPersonMode) {
        this.firstPersonMode = firstPersonMode;
        if (firstPersonMode) {
            orbit.setEnabled(false);
            firstPerson.syncFromCamera();
            firstPerson.setEnabled(true);
        } else {
            firstPerson.setEnabled(false);
            orbit.setEnabled(true);
        }
        input.setCursorCaptured(firstPersonMode);
        EngineLog.info("demo", firstPersonMode
                ? "cámara en primera persona; ratón capturado"
                : "cámara orbital; cursor libre");
    }
}
