package mandarina.input;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InputTest {

    private final FakeInputSource source = new FakeInputSource();
    private final InputMap map = InputMap.builder()
            .bind("forward", Key.W, Key.UP)
            .bind("back", Key.S)
            .bind("left", Key.A)
            .bind("right", Key.D)
            .bind("jump", Key.SPACE)
            .bindMouse("shoot", MouseButton.LEFT)
            .build();
    private final Input input = new Input(source, map);

    @Test
    void actionIsDownWhenAnyOfItsKeysIsDown() {
        source.keyDown(Key.W);

        assertTrue(input.isDown("forward"));
        assertFalse(input.isDown("back"));
    }

    @Test
    void actionIsDownWhenItsMouseButtonIsDown() {
        source.mouseDown(MouseButton.LEFT);

        assertTrue(input.isDown("shoot"));
    }

    @Test
    void wasPressedReportsNewKeysAndButtonsOnlyDuringTheFrame() {
        source.keyDown(Key.SPACE).mouseDown(MouseButton.LEFT);

        assertTrue(input.wasPressed("jump"));
        assertTrue(input.wasPressed("shoot"));

        source.endFrame();

        assertFalse(input.wasPressed("jump"));
        assertFalse(input.wasPressed("shoot"));
        assertTrue(input.isDown("jump"));
        assertTrue(input.isDown("shoot"));
    }

    @Test
    void axisCombinesTwoActions() {
        assertEquals(0, input.axis("left", "right"));

        source.keyDown(Key.D);
        assertEquals(1, input.axis("left", "right"));

        source.keyDown(Key.A);
        assertEquals(0, input.axis("left", "right"));

        source.keyUp(Key.D);
        assertEquals(-1, input.axis("left", "right"));
    }

    @Test
    void unknownActionFailsWithTheAvailableActions() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> input.isDown("jump "));

        assertTrue(error.getMessage().contains("jump "));
        assertTrue(error.getMessage().contains("forward"));
    }

    @Test
    void rawQueriesAndDeltasAreForwarded() {
        source.keyDown(Key.E).mouseDown(MouseButton.RIGHT).mouseDelta(4, -2).scroll(1);

        assertTrue(input.isKeyDown(Key.E));
        assertTrue(input.wasKeyPressed(Key.E));
        assertTrue(input.isMouseDown(MouseButton.RIGHT));
        assertTrue(input.wasMousePressed(MouseButton.RIGHT));
        assertEquals(4, input.mouseDeltaX());
        assertEquals(-2, input.mouseDeltaY());
        assertEquals(1, input.scrollDelta());
    }

    @Test
    void mousePositionAndReleaseAreForwarded() {
        source.mousePosition(120, 45);

        assertEquals(120, input.mouseX());
        assertEquals(45, input.mouseY());

        source.mouseDown(MouseButton.LEFT).endFrame();
        source.mouseUp(MouseButton.LEFT);

        assertTrue(input.wasMouseReleased(MouseButton.LEFT));
        assertFalse(input.isMouseDown(MouseButton.LEFT));

        source.endFrame();

        assertFalse(input.wasMouseReleased(MouseButton.LEFT));
    }

    @Test
    void cursorCaptureIsForwarded() {
        assertFalse(input.isCursorCaptured());

        input.setCursorCaptured(true);

        assertTrue(input.isCursorCaptured());
        assertTrue(source.isCursorCaptured());
    }
}
