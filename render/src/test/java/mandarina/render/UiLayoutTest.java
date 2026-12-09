package mandarina.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiLayoutTest {

    @Test
    void panelUsesAnchorAndPadding() {
        UiLayout layout = new UiLayout();
        layout.panel("p", Anchor.CENTER, 400, 200, UiInsets.all(20))
                .slot("p.slot");

        layout.compute(800, 600);

        assertEquals(new UiRect(200, 200, 400, 200), layout.rect("p"));
        assertEquals(new UiRect(220, 220, 360, 160), layout.rect("p.slot"));
    }

    @Test
    void columnStacksFixedSlotsWithGap() {
        UiLayout layout = new UiLayout();
        layout.panel("p", Anchor.TOP_LEFT, 300, 300)
                .column("c", 10)
                .slot("a", 40)
                .slot("b", 60);

        layout.compute(800, 600);

        assertEquals(new UiRect(0, 0, 300, 40), layout.rect("a"));
        assertEquals(new UiRect(0, 50, 300, 60), layout.rect("b"));
    }

    @Test
    void fillSlotsShareRemainingSpace() {
        UiLayout layout = new UiLayout();
        layout.panel("p", Anchor.TOP_LEFT, 300, 300)
                .column("c", 10)
                .slot("a", 40)
                .slot("f1", UiSize.fill())
                .slot("f2", UiSize.fill());

        layout.compute(800, 600);

        assertEquals(new UiRect(0, 0, 300, 40), layout.rect("a"));
        assertEquals(new UiRect(0, 50, 300, 120), layout.rect("f1"));
        assertEquals(new UiRect(0, 180, 300, 120), layout.rect("f2"));
    }

    @Test
    void rowStacksHorizontally() {
        UiLayout layout = new UiLayout();
        layout.panel("p", Anchor.TOP_LEFT, 300, 100)
                .row("r", 10)
                .slot("a", 50)
                .slot("b", UiSize.fill());

        layout.compute(800, 600);

        assertEquals(new UiRect(0, 0, 50, 100), layout.rect("a"));
        assertEquals(new UiRect(60, 0, 240, 100), layout.rect("b"));
    }

    @Test
    void alignmentAppliesOnCrossAxis() {
        UiLayout layout = new UiLayout();
        layout.panel("p", Anchor.TOP_LEFT, 300, 100)
                .row("r", 0)
                .align(UiAlign.CENTER)
                .slot("a", UiSize.percent(0.5f), UiSize.fixed(20));

        layout.compute(800, 600);

        assertEquals(new UiRect(0, 40, 150, 20), layout.rect("a"));
    }

    @Test
    void nestedColumnAndRowCompute() {
        UiLayout layout = new UiLayout();
        UiLayout.Column column = layout
                .panel("p", Anchor.TOP_LEFT, 300, 300, UiInsets.all(10))
                .column("c", 10)
                .slot("title", 20);
        column.row("body", 10)
                .slot("left", 100)
                .slot("right", UiSize.fill());

        layout.compute(800, 600);

        assertEquals(new UiRect(10, 10, 280, 20), layout.rect("title"));
        assertEquals(new UiRect(10, 40, 280, 250), layout.rect("body"));
        assertEquals(new UiRect(10, 40, 100, 250), layout.rect("left"));
        assertEquals(new UiRect(120, 40, 170, 250), layout.rect("right"));
    }

    @Test
    void multipleRootsAreIndependent() {
        UiLayout layout = new UiLayout();
        layout.panel("a", Anchor.TOP_LEFT, 100, 50).slot("a.slot");
        layout.panel("b", Anchor.BOTTOM_RIGHT, 100, 50, UiInsets.NONE, -10, -10)
                .slot("b.slot");

        layout.compute(800, 600);

        assertEquals(new UiRect(0, 0, 100, 50), layout.rect("a"));
        assertEquals(new UiRect(690, 540, 100, 50), layout.rect("b"));
    }

    @Test
    void clearRemovesRoots() {
        UiLayout layout = new UiLayout();
        layout.panel("p", Anchor.CENTER, 100, 100).slot("s");
        assertTrue(!layout.isEmpty());

        layout.clear();

        assertTrue(layout.isEmpty());
        assertThrows(IllegalArgumentException.class, () -> layout.rect("p"));
    }

    @Test
    void rectBeforeComputeFails() {
        UiLayout layout = new UiLayout();
        layout.panel("p", Anchor.CENTER, 100, 100).slot("s");

        assertThrows(IllegalArgumentException.class, () -> layout.rect("p"));
    }

    @Test
    void duplicateIdsFail() {
        UiLayout layout = new UiLayout();
        layout.panel("p", Anchor.CENTER, 100, 100);

        assertThrows(IllegalArgumentException.class, () -> layout.panel("p", Anchor.CENTER, 10, 10));
    }

    @Test
    void duplicatePanelChildFails() {
        UiLayout layout = new UiLayout();
        UiLayout.Panel panel = layout.panel("p", Anchor.CENTER, 100, 100);
        panel.slot("s");

        assertThrows(IllegalStateException.class, () -> panel.column("c", 0));
    }

    @Test
    void negativeGapFails() {
        UiLayout layout = new UiLayout();
        UiLayout.Column column = layout.panel("p", Anchor.CENTER, 100, 100).column("c", 0);

        assertThrows(IllegalArgumentException.class, () -> column.gap(-1));
    }
}
