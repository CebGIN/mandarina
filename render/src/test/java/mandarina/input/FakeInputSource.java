package mandarina.input;

import java.util.EnumSet;
import java.util.Set;

/**
 * Fuente de entrada en memoria para tests. No abre ventana ni toca GLFW.
 */
public final class FakeInputSource implements InputSource {

    private final Set<Key> keysDown = EnumSet.noneOf(Key.class);
    private final Set<Key> keysPressed = EnumSet.noneOf(Key.class);
    private final Set<MouseButton> buttonsDown = EnumSet.noneOf(MouseButton.class);
    private final Set<MouseButton> buttonsPressed = EnumSet.noneOf(MouseButton.class);
    private final Set<MouseButton> buttonsReleased = EnumSet.noneOf(MouseButton.class);

    private float mouseX;
    private float mouseY;
    private float mouseDeltaX;
    private float mouseDeltaY;
    private float scrollDelta;
    private boolean cursorCaptured;

    public FakeInputSource keyDown(Key key) {
        keysDown.add(key);
        keysPressed.add(key);
        return this;
    }

    public FakeInputSource keyUp(Key key) {
        keysDown.remove(key);
        return this;
    }

    public FakeInputSource press(Key key) {
        keysPressed.add(key);
        return this;
    }

    public FakeInputSource mouseDown(MouseButton button) {
        buttonsDown.add(button);
        buttonsPressed.add(button);
        return this;
    }

    public FakeInputSource mouseUp(MouseButton button) {
        buttonsDown.remove(button);
        buttonsReleased.add(button);
        return this;
    }

    public FakeInputSource mousePosition(float x, float y) {
        this.mouseX = x;
        this.mouseY = y;
        return this;
    }

    public FakeInputSource mouseDelta(float x, float y) {
        this.mouseDeltaX = x;
        this.mouseDeltaY = y;
        return this;
    }

    public FakeInputSource scroll(float amount) {
        this.scrollDelta = amount;
        return this;
    }

    /** Simula el final del frame: limpia pulsaciones, deltas y rueda. */
    public void endFrame() {
        keysPressed.clear();
        buttonsPressed.clear();
        buttonsReleased.clear();
        mouseDeltaX = 0;
        mouseDeltaY = 0;
        scrollDelta = 0;
    }

    @Override
    public boolean isKeyDown(Key key) {
        return keysDown.contains(key);
    }

    @Override
    public boolean wasKeyPressed(Key key) {
        return keysPressed.contains(key);
    }

    @Override
    public boolean isMouseDown(MouseButton button) {
        return buttonsDown.contains(button);
    }

    @Override
    public boolean wasMousePressed(MouseButton button) {
        return buttonsPressed.contains(button);
    }

    @Override
    public boolean wasMouseReleased(MouseButton button) {
        return buttonsReleased.contains(button);
    }

    @Override
    public float mouseX() {
        return mouseX;
    }

    @Override
    public float mouseY() {
        return mouseY;
    }

    @Override
    public float mouseDeltaX() {
        return mouseDeltaX;
    }

    @Override
    public float mouseDeltaY() {
        return mouseDeltaY;
    }

    @Override
    public float scrollDelta() {
        return scrollDelta;
    }

    @Override
    public void setCursorCaptured(boolean captured) {
        this.cursorCaptured = captured;
    }

    @Override
    public boolean isCursorCaptured() {
        return cursorCaptured;
    }
}
