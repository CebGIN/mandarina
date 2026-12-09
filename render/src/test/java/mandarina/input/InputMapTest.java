package mandarina.input;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InputMapTest {

    @Test
    void bindsMultipleKeysAndMouseButtonsToOneAction() {
        InputMap map = InputMap.builder()
                .bind("forward", Key.W, Key.UP)
                .bindMouse("shoot", MouseButton.LEFT, MouseButton.RIGHT)
                .build();

        assertEquals(2, map.keys("forward").size());
        assertTrue(map.keys("forward").contains(Key.W));
        assertTrue(map.keys("forward").contains(Key.UP));
        assertEquals(2, map.mouseButtons("shoot").size());
        assertTrue(map.has("forward"));
        assertTrue(map.has("shoot"));
        assertEquals(2, map.actions().size());
    }

    @Test
    void laterBindingsAccumulateWithoutDuplicates() {
        InputMap map = InputMap.builder()
                .bind("forward", Key.W)
                .bind("forward", Key.W, Key.UP)
                .build();

        assertEquals(2, map.keys("forward").size());
    }

    @Test
    void bindingsDoNotKeepAReferenceToTheCallerArray() {
        Key[] keys = {Key.W};
        InputMap.Builder builder = InputMap.builder().bind("forward", keys);
        keys[0] = Key.S;
        InputMap map = builder.build();

        assertEquals(1, map.keys("forward").size());
        assertEquals(Key.W, map.keys("forward").get(0));
    }

    @Test
    void unboundActionReturnsEmptyLists() {
        InputMap map = InputMap.empty();

        assertTrue(map.keys("unknown").isEmpty());
        assertTrue(map.mouseButtons("unknown").isEmpty());
        assertFalse(map.has("unknown"));
    }

    @Test
    void rejectsBlankActionsAndEmptyBindings() {
        assertThrows(IllegalArgumentException.class, () -> InputMap.builder().bind(" ", Key.W));
        assertThrows(IllegalArgumentException.class, () -> InputMap.builder().bind("jump"));
        assertThrows(IllegalArgumentException.class, () -> InputMap.builder().bindMouse("shoot"));
    }
}
