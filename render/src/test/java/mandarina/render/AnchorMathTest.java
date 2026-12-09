package mandarina.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnchorMathTest {

    @Test
    void leftAnchorsStartAtZero() {
        assertEquals(0, AnchorMath.originX(Anchor.TOP_LEFT, 800, 100, 0));
        assertEquals(0, AnchorMath.originX(Anchor.CENTER_LEFT, 800, 100, 0));
        assertEquals(0, AnchorMath.originX(Anchor.BOTTOM_LEFT, 800, 100, 0));
    }

    @Test
    void horizontalAnchorsCenters() {
        assertEquals(350, AnchorMath.originX(Anchor.TOP_CENTER, 800, 100, 0));
        assertEquals(350, AnchorMath.originX(Anchor.CENTER, 800, 100, 0));
        assertEquals(350, AnchorMath.originX(Anchor.BOTTOM_CENTER, 800, 100, 0));
    }

    @Test
    void rightAnchorsAlignRightEdge() {
        assertEquals(700, AnchorMath.originX(Anchor.TOP_RIGHT, 800, 100, 0));
        assertEquals(700, AnchorMath.originX(Anchor.CENTER_RIGHT, 800, 100, 0));
        assertEquals(700, AnchorMath.originX(Anchor.BOTTOM_RIGHT, 800, 100, 0));
    }

    @Test
    void verticalAnchorsStartAtZero() {
        assertEquals(0, AnchorMath.originY(Anchor.TOP_LEFT, 600, 50, 0));
        assertEquals(0, AnchorMath.originY(Anchor.TOP_CENTER, 600, 50, 0));
        assertEquals(0, AnchorMath.originY(Anchor.TOP_RIGHT, 600, 50, 0));
    }

    @Test
    void middleAnchorsCenterVertically() {
        assertEquals(275, AnchorMath.originY(Anchor.CENTER_LEFT, 600, 50, 0));
        assertEquals(275, AnchorMath.originY(Anchor.CENTER, 600, 50, 0));
        assertEquals(275, AnchorMath.originY(Anchor.CENTER_RIGHT, 600, 50, 0));
    }

    @Test
    void bottomAnchorsAlignBottomEdge() {
        assertEquals(550, AnchorMath.originY(Anchor.BOTTOM_LEFT, 600, 50, 0));
        assertEquals(550, AnchorMath.originY(Anchor.BOTTOM_CENTER, 600, 50, 0));
        assertEquals(550, AnchorMath.originY(Anchor.BOTTOM_RIGHT, 600, 50, 0));
    }

    @Test
    void offsetsAreAddedToAnchorBase() {
        assertEquals(16, AnchorMath.originX(Anchor.BOTTOM_LEFT, 800, 100, 16));
        assertEquals(684, AnchorMath.originX(Anchor.BOTTOM_RIGHT, 800, 100, -16));
        assertEquals(390, AnchorMath.originX(Anchor.CENTER, 800, 100, 40));
        assertEquals(526, AnchorMath.originY(Anchor.BOTTOM_LEFT, 600, 50, -24));
        assertEquals(235, AnchorMath.originY(Anchor.CENTER, 600, 50, -40));
    }

    @Test
    void elementLargerThanParentStillWorks() {
        assertEquals(-100, AnchorMath.originX(Anchor.CENTER, 100, 300, 0));
        assertEquals(-50, AnchorMath.originY(Anchor.CENTER, 100, 200, 0));
    }
}
