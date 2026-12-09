package mandarina.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpritePassOrderTest {

    @Test
    void higherLayersAreDrawnLater() {
        assertTrue(SpritePass.compareOrder(1, 100, 0, 0) > 0);
        assertTrue(SpritePass.compareOrder(0, 0, 1, 100) < 0);
    }

    @Test
    void withinALayerFartherSpritesComeFirst() {
        assertTrue(SpritePass.compareOrder(0, 10, 0, 20) > 0);
        assertTrue(SpritePass.compareOrder(0, 20, 0, 10) < 0);
        assertEquals(0, SpritePass.compareOrder(0, 10, 0, 10));
    }
}
