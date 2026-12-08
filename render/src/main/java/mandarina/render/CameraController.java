package mandarina.render;

import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;
import org.lwjgl.glfw.GLFW;

/**
 * Control de cámara con el ratón: arrastrar con el botón izquierdo orbita y
 * la rueda acerca o aleja.
 *
 * <p>Es un módulo libre en prioridad 900, anterior al render (1000), para que
 * el frame se dibuje con la cámara ya actualizada. Como está solo en su tier,
 * corre en el hilo del bucle y lee la entrada sin carreras.
 */
@EngineModule(id = "camera", priority = 900, autoInstall = false)
public final class CameraController implements FreeStep {

    private Window window;
    private Camera camera;

    @Override
    public void onStart(EngineServices services) {
        window = services.require(Window.class, "camera");
        camera = services.require(Camera.class, "camera");
    }

    @Override
    public void onFrame(FrameContext frame) {
        if (window.isMouseDown(GLFW.GLFW_MOUSE_BUTTON_LEFT)) {
            camera.orbit(
                    -window.mouseDeltaX() * 0.005f,
                    window.mouseDeltaY() * 0.005f
            );
        }
        float scroll = window.scrollDelta();
        if (scroll != 0) {
            camera.zoom(scroll);
        }
    }
}
