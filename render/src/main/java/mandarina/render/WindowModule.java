package mandarina.render;

import mandarina.core.EngineControl;
import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;

/**
 * Crea la ventana GLFW y publica el servicio {@link Window}.
 *
 * <p>Va en la prioridad 0 para que su {@code onStart} ocurra antes que el del
 * render y pueda registrar la ventana. Su {@code onFrame} hace
 * {@code glfwPollEvents} al principio del frame; el intercambio de buffers lo
 * hace el renderer al final.
 */
@EngineModule(id = "window", priority = 0, autoInstall = false)
public final class WindowModule implements FreeStep {

    private final int width;
    private final int height;
    private final boolean vsync;
    private final String title;

    private Window window;
    private EngineControl control;

    public WindowModule(int width, int height, boolean vsync) {
        this(width, height, vsync, "Mandarina");
    }

    public WindowModule(int width, int height, boolean vsync, String title) {
        this.width = width;
        this.height = height;
        this.vsync = vsync;
        this.title = title;
    }

    @Override
    public void onStart(EngineServices services) {
        control = services.require(EngineControl.class, "window");
        window = new Window(width, height, title, vsync);
        services.register(Window.class, window);
    }

    @Override
    public void onFrame(FrameContext frame) {
        window.pollEvents();
        if (window.shouldClose()) {
            control.requestShutdown();
        }
    }

    @Override
    public void onStop() {
        if (window != null) {
            window.close();
            window = null;
        }
    }
}
