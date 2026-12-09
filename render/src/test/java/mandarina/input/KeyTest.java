package mandarina.input;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeyTest {

    @Test
    void everyKeyHasABUniqueGlfwCode() {
        Set<Integer> codes = new HashSet<>();
        for (Key key : Key.values()) {
            assertTrue(key.glfwCode() > 0, "Código inválido para " + key);
            assertTrue(codes.add(key.glfwCode()), "Código duplicado para " + key);
        }
    }

    @Test
    void commonKeysMatchGlfw() {
        assertEquals(32, Key.SPACE.glfwCode());
        assertEquals(87, Key.W.glfwCode());
        assertEquals(48, Key.DIGIT_0.glfwCode());
        assertEquals(256, Key.ESCAPE.glfwCode());
        assertEquals(265, Key.UP.glfwCode());
        assertEquals(290, Key.F1.glfwCode());
        assertEquals(320, Key.KP_0.glfwCode());
        assertEquals(340, Key.LEFT_SHIFT.glfwCode());
    }

    @Test
    void mouseButtonsHaveUniqueCodes() {
        Set<Integer> codes = new HashSet<>();
        for (MouseButton button : MouseButton.values()) {
            assertTrue(codes.add(button.glfwCode()), "Código duplicado para " + button);
        }
        assertEquals(0, MouseButton.LEFT.glfwCode());
        assertEquals(1, MouseButton.RIGHT.glfwCode());
        assertEquals(2, MouseButton.MIDDLE.glfwCode());
    }
}
