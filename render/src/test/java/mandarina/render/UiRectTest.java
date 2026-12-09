package mandarina.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiRectTest {

    @Test
    void containsUsesExclusiveRightAndBottomEdges() {
        UiRect rect = new UiRect(10, 20, 100, 50);

        assertTrue(rect.contains(10, 20));
        assertTrue(rect.contains(109.9f, 69.9f));
        assertFalse(rect.contains(110, 30));
        assertFalse(rect.contains(50, 70));
        assertFalse(rect.contains(9, 30));
    }

    @Test
    void exposesEdgesAndCenter() {
        UiRect rect = new UiRect(10, 20, 100, 50);

        assertEquals(110, rect.right());
        assertEquals(70, rect.bottom());
        assertEquals(60, rect.centerX());
        assertEquals(45, rect.centerY());
    }

    @Test
    void insetAndTranslate() {
        UiRect rect = new UiRect(10, 20, 100, 50);

        assertEquals(new UiRect(15, 26, 90, 38), rect.inset(UiInsets.symmetric(5, 6)));
        assertEquals(new UiRect(0, 0, 100, 50), rect.translate(-10, -20));
        assertEquals(new UiRect(10, 20, 20, 10), rect.withSize(20, 10));
    }

    @Test
    void insetClampsToZeroSize() {
        UiRect rect = new UiRect(0, 0, 10, 10);

        assertEquals(new UiRect(20, 20, 0, 0), rect.inset(20));
    }

    @Test
    void rejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new UiRect(0, 0, -1, 10));
        assertThrows(IllegalArgumentException.class, () -> new UiRect(Float.NaN, 0, 10, 10));
    }
}
