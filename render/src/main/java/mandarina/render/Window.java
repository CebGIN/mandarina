package mandarina.render;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.Callbacks;
import org.lwjgl.glfw.GLFWCursorPosCallback;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.glfw.GLFWFramebufferSizeCallback;
import org.lwjgl.glfw.GLFWKeyCallback;
import org.lwjgl.glfw.GLFWMouseButtonCallback;
import org.lwjgl.glfw.GLFWScrollCallback;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;

import java.nio.IntBuffer;

/**
 * Ventana GLFW con contexto OpenGL 3.3 core.
 *
 * <p>Expone entrada mínima: teclas mantenidas, teclas pulsadas en el frame,
 * botones del ratón, delta del cursor y rueda. El estado "pulsado en este
 * frame" se limpia en {@link #endFrame()}, que debe llamarse después de que
 * todos los módulos libres hayan leído la entrada (el renderer lo hace al
 * final).
 *
 * <p>Solo hay una ventana por proceso. Llamar a {@link #close()} termina GLFW.
 */
public final class Window implements AutoCloseable {

    private final long handle;
    private final GLFWKeyCallback keyCallback;
    private final GLFWMouseButtonCallback mouseButtonCallback;
    private final GLFWCursorPosCallback cursorPosCallback;
    private final GLFWScrollCallback scrollCallback;
    private final GLFWFramebufferSizeCallback framebufferSizeCallback;

    private final boolean[] keys = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private final boolean[] pressed = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private final boolean[] mouseButtons = new boolean[GLFW.GLFW_MOUSE_BUTTON_LAST + 1];

    private int width;
    private int height;
    private double lastMouseX;
    private double lastMouseY;
    private boolean firstMouse = true;
    private float mouseDeltaX;
    private float mouseDeltaY;
    private float scrollDelta;
    private boolean closed;

    public Window(int width, int height, String title, boolean vsync) {
        this.width = width;
        this.height = height;

        GLFWErrorCallback.createPrint(System.err).set();
        if (!GLFW.glfwInit()) {
            throw new GlException("No se pudo inicializar GLFW. ¿Hay un servidor gráfico disponible? "
                    + "En Linux sin pantalla usa --headless para la demo.");
        }

        try {
            GLFW.glfwDefaultWindowHints();
            GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR, 3);
            GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR, 3);
            GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE, GLFW.GLFW_OPENGL_CORE_PROFILE);
            GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_FORWARD_COMPAT, GLFW.GLFW_TRUE);
            GLFW.glfwWindowHint(GLFW.GLFW_RESIZABLE, GLFW.GLFW_TRUE);

            handle = GLFW.glfwCreateWindow(width, height, title, 0L, 0L);
            if (handle == 0L) {
                throw new GlException("No se pudo crear la ventana OpenGL 3.3 de "
                        + width + "x" + height + ". Revisa los drivers de la GPU.");
            }

            GLFW.glfwMakeContextCurrent(handle);
            GLFW.glfwSwapInterval(vsync ? 1 : 0);
            GL.createCapabilities();
            refreshFramebufferSize();

            keyCallback = GLFWKeyCallback.create((window, key, scancode, action, mods) -> {
                if (key < 0 || key >= keys.length) {
                    return;
                }
                if (action == GLFW.GLFW_PRESS) {
                    keys[key] = true;
                    pressed[key] = true;
                } else if (action == GLFW.GLFW_RELEASE) {
                    keys[key] = false;
                }
            });
            GLFW.glfwSetKeyCallback(handle, keyCallback);

            mouseButtonCallback = GLFWMouseButtonCallback.create((window, button, action, mods) -> {
                if (button >= 0 && button < mouseButtons.length) {
                    mouseButtons[button] = action == GLFW.GLFW_PRESS;
                }
            });
            GLFW.glfwSetMouseButtonCallback(handle, mouseButtonCallback);

            cursorPosCallback = GLFWCursorPosCallback.create((window, x, y) -> {
                if (firstMouse) {
                    lastMouseX = x;
                    lastMouseY = y;
                    firstMouse = false;
                    return;
                }
                mouseDeltaX += (float) (x - lastMouseX);
                mouseDeltaY += (float) (y - lastMouseY);
                lastMouseX = x;
                lastMouseY = y;
            });
            GLFW.glfwSetCursorPosCallback(handle, cursorPosCallback);

            scrollCallback = GLFWScrollCallback.create((window, xOffset, yOffset) -> {
                scrollDelta += (float) yOffset;
            });
            GLFW.glfwSetScrollCallback(handle, scrollCallback);

            framebufferSizeCallback = GLFWFramebufferSizeCallback.create((window, newWidth, newHeight) -> {
                this.width = newWidth;
                this.height = newHeight;
            });
            GLFW.glfwSetFramebufferSizeCallback(handle, framebufferSizeCallback);
        } catch (RuntimeException e) {
            GLFW.glfwTerminate();
            GLFWErrorCallback callback = GLFW.glfwSetErrorCallback(null);
            if (callback != null) {
                callback.free();
            }
            throw e;
        }
    }

    public long handle() {
        return handle;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public void pollEvents() {
        GLFW.glfwPollEvents();
    }

    public boolean shouldClose() {
        return GLFW.glfwWindowShouldClose(handle);
    }

    public boolean isKeyDown(int key) {
        return key >= 0 && key < keys.length && keys[key];
    }

    /** ¿Se pulsó la tecla en este frame? Se limpia en {@link #endFrame()}. */
    public boolean wasKeyPressed(int key) {
        return key >= 0 && key < pressed.length && pressed[key];
    }

    public boolean isMouseDown(int button) {
        return button >= 0 && button < mouseButtons.length && mouseButtons[button];
    }

    public float mouseDeltaX() {
        return mouseDeltaX;
    }

    public float mouseDeltaY() {
        return mouseDeltaY;
    }

    public float scrollDelta() {
        return scrollDelta;
    }

    public void setTitle(String title) {
        GLFW.glfwSetWindowTitle(handle, title);
    }

    /** Intercambia buffers y limpia el estado de entrada de un solo frame. */
    public void endFrame() {
        GLFW.glfwSwapBuffers(handle);
        java.util.Arrays.fill(pressed, false);
        mouseDeltaX = 0;
        mouseDeltaY = 0;
        scrollDelta = 0;
    }

    private void refreshFramebufferSize() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            GLFW.glfwGetFramebufferSize(handle, w, h);
            if (w.get(0) > 0) {
                width = w.get(0);
            }
            if (h.get(0) > 0) {
                height = h.get(0);
            }
        }
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        Callbacks.glfwFreeCallbacks(handle);
        GLFW.glfwDestroyWindow(handle);
        GLFW.glfwTerminate();
        GLFWErrorCallback callback = GLFW.glfwSetErrorCallback(null);
        if (callback != null) {
            callback.free();
        }
    }
}
