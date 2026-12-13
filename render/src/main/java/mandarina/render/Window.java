package mandarina.render;

import mandarina.input.InputSource;
import mandarina.input.Key;
import mandarina.input.MouseButton;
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
 * <p>Implementa {@link InputSource}: el paquete {@code mandarina.input} traduce
 * estas teclas a acciones sin que el juego dependa de GLFW. También controla la
 * captura del cursor para vistas en primera persona.
 *
 * <p>Solo hay una ventana por proceso. Llamar a {@link #close()} termina GLFW.
 */
public final class Window implements AutoCloseable, InputSource {

    private final long handle;
    private final GLFWKeyCallback keyCallback;
    private final GLFWMouseButtonCallback mouseButtonCallback;
    private final GLFWCursorPosCallback cursorPosCallback;
    private final GLFWScrollCallback scrollCallback;
    private final GLFWFramebufferSizeCallback framebufferSizeCallback;

    private final boolean[] keys = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private final boolean[] pressed = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private final boolean[] mouseButtons = new boolean[GLFW.GLFW_MOUSE_BUTTON_LAST + 1];
    private final boolean[] mousePressed = new boolean[GLFW.GLFW_MOUSE_BUTTON_LAST + 1];
    private final boolean[] mouseReleased = new boolean[GLFW.GLFW_MOUSE_BUTTON_LAST + 1];

    private int width;
    private int height;
    private int windowWidth;
    private int windowHeight;
    private double cursorX;
    private double cursorY;
    private double lastMouseX;
    private double lastMouseY;
    private boolean firstMouse = true;
    private boolean cursorCaptured;
    private float mouseDeltaX;
    private float mouseDeltaY;
    private float scrollDelta;
    private boolean closed;

    public Window(int width, int height, String title, boolean vsync) {
        this.width = width;
        this.height = height;

        applyPlatformHint();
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
                    if (action == GLFW.GLFW_PRESS) {
                        mouseButtons[button] = true;
                        mousePressed[button] = true;
                    } else if (action == GLFW.GLFW_RELEASE) {
                        mouseButtons[button] = false;
                        mouseReleased[button] = true;
                    }
                }
            });
            GLFW.glfwSetMouseButtonCallback(handle, mouseButtonCallback);

            cursorPosCallback = GLFWCursorPosCallback.create((window, x, y) -> {
                cursorX = x;
                cursorY = y;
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
                refreshFramebufferSize();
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

    /** ¿Se pulsó el botón en este frame? Se limpia en {@link #endFrame()}. */
    public boolean wasMousePressed(int button) {
        return button >= 0 && button < mousePressed.length && mousePressed[button];
    }

    /** ¿Se soltó el botón en este frame? Se limpia en {@link #endFrame()}. */
    public boolean wasMouseReleased(int button) {
        return button >= 0 && button < mouseReleased.length && mouseReleased[button];
    }

    /** @return posición X del cursor en coordenadas de ventana */
    public double cursorX() {
        return cursorX;
    }

    /** @return posición Y del cursor en coordenadas de ventana */
    public double cursorY() {
        return cursorY;
    }

    @Override
    public float mouseX() {
        if (windowWidth <= 0 || width <= 0) {
            return (float) cursorX;
        }
        return (float) (cursorX * width / windowWidth);
    }

    @Override
    public float mouseY() {
        if (windowHeight <= 0 || height <= 0) {
            return (float) cursorY;
        }
        return (float) (cursorY * height / windowHeight);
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

    /**
     * Captura o libera el cursor.
     *
     * <p>Capturado: GLFW oculta el cursor, lo mantiene dentro de la ventana y
     * entrega movimiento relativo sin límites. Es el modo de una vista en
     * primera persona. Al cambiar de modo se descarta el primer delta para que
     * el cursor no dé un salto.
     *
     * @param captured {@code true} para capturar el cursor
     */
    @Override
    public void setCursorCaptured(boolean captured) {
        if (cursorCaptured == captured) {
            return;
        }
        cursorCaptured = captured;
        GLFW.glfwSetInputMode(handle, GLFW.GLFW_CURSOR,
                captured ? GLFW.GLFW_CURSOR_DISABLED : GLFW.GLFW_CURSOR_NORMAL);
        firstMouse = true;
    }

    @Override
    public boolean isCursorCaptured() {
        return cursorCaptured;
    }

    @Override
    public boolean isKeyDown(Key key) {
        return isKeyDown(key.glfwCode());
    }

    @Override
    public boolean wasKeyPressed(Key key) {
        return wasKeyPressed(key.glfwCode());
    }

    @Override
    public boolean isMouseDown(MouseButton button) {
        return isMouseDown(button.glfwCode());
    }

    @Override
    public boolean wasMousePressed(MouseButton button) {
        return wasMousePressed(button.glfwCode());
    }

    @Override
    public boolean wasMouseReleased(MouseButton button) {
        return wasMouseReleased(button.glfwCode());
    }

    public void setTitle(String title) {
        GLFW.glfwSetWindowTitle(handle, title);
    }

    /** Intercambia buffers y limpia el estado de entrada de un solo frame. */
    public void endFrame() {
        GLFW.glfwSwapBuffers(handle);
        java.util.Arrays.fill(pressed, false);
        java.util.Arrays.fill(mousePressed, false);
        java.util.Arrays.fill(mouseReleased, false);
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
            GLFW.glfwGetWindowSize(handle, w, h);
            if (w.get(0) > 0) {
                windowWidth = w.get(0);
            }
            if (h.get(0) > 0) {
                windowHeight = h.get(0);
            }
        }
    }

    /**
     * Aplica la plataforma indicada por {@code -Dmandarina.platform=x11} o
     * {@code -Dmandarina.platform=wayland} antes de inicializar GLFW. Sin
     * propiedad, GLFW elige la plataforma disponible.
     */
    private static void applyPlatformHint() {
        String requested = System.getProperty("mandarina.platform", "").trim();
        if (requested.isEmpty() || requested.equalsIgnoreCase("any")
                || requested.equalsIgnoreCase("native")) {
            return;
        }
        int platform;
        if (requested.equalsIgnoreCase("x11")) {
            platform = GLFW.GLFW_PLATFORM_X11;
        } else if (requested.equalsIgnoreCase("wayland")) {
            platform = GLFW.GLFW_PLATFORM_WAYLAND;
        } else {
            throw new GlException("Plataforma GLFW desconocida: " + requested
                    + ". Usa x11, wayland o native.");
        }
        GLFW.glfwInitHint(GLFW.GLFW_PLATFORM, platform);
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        // Wayland encola un frame callback en el ultimo swap; drenarlo antes de
        // terminar evita el SIGSEGV de wl_display_disconnect (GLFW #2744).
        GLFW.glfwPollEvents();
        Callbacks.glfwFreeCallbacks(handle);
        GLFW.glfwDestroyWindow(handle);
        GLFW.glfwTerminate();
        GLFWErrorCallback callback = GLFW.glfwSetErrorCallback(null);
        if (callback != null) {
            callback.free();
        }
    }
}
