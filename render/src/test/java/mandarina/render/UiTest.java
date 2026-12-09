package mandarina.render;

import mandarina.math.Vec4;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiTest {

    private static final Vec4 WHITE = new Vec4(1, 1, 1, 1);
    private static final TextureData TEXTURE = TextureData.solid(2, 2, new mandarina.math.Vec3(1, 1, 1));

    @Test
    void startsEmptyOnDefaultLayer() {
        Ui ui = new Ui();

        assertTrue(ui.isEmpty());
        assertEquals(0, ui.commandCount());
        assertEquals(UiLayer.DEFAULT, ui.layer());
    }

    @Test
    void storesCommandsByLayer() {
        Ui ui = new Ui();

        ui.text("hola", 10, 20, 1.5f, WHITE);
        ui.layer(UiLayer.HUD);
        ui.rect(4, 5, 30, 40, WHITE);
        ui.image(TEXTURE, 6, 7, 16, 16, WHITE);

        assertEquals(3, ui.commandCount());
        assertEquals(1, ui.commands(UiLayer.DEFAULT).size());
        assertEquals(2, ui.commands(UiLayer.HUD).size());
        assertTrue(ui.commands(UiLayer.MENU).isEmpty());
        assertFalse(ui.isEmpty());
    }

    @Test
    void clearRemovesCommandsAndRestoresDefaultLayer() {
        Ui ui = new Ui();
        ui.layer(UiLayer.MENU);
        ui.text("pausa", 0, 0, 2, WHITE);

        ui.clear();

        assertTrue(ui.isEmpty());
        assertEquals(0, ui.commandCount());
        assertEquals(UiLayer.DEFAULT, ui.layer());
    }

    @Test
    void textKeepsAnchorOffsetAndScale() {
        Ui ui = new Ui();
        ui.text("hola", Anchor.CENTER, 4, -8, 2.5f, WHITE);

        Ui.Text command = assertInstanceOf(Ui.Text.class, ui.commands(UiLayer.DEFAULT).get(0));
        assertEquals("hola", command.text());
        assertEquals(Anchor.CENTER, command.anchor());
        assertEquals(4, command.offsetX());
        assertEquals(-8, command.offsetY());
        assertEquals(2.5f, command.scale());
    }

    @Test
    void rectKeepsSize() {
        Ui ui = new Ui();
        ui.rect(Anchor.BOTTOM_RIGHT, -12, -12, 40, 18, WHITE);

        Ui.Rect command = assertInstanceOf(Ui.Rect.class, ui.commands(UiLayer.DEFAULT).get(0));
        assertEquals(Anchor.BOTTOM_RIGHT, command.anchor());
        assertEquals(40, command.width());
        assertEquals(18, command.height());
    }

    @Test
    void rejectsInvalidTextScale() {
        Ui ui = new Ui();

        assertThrows(IllegalArgumentException.class, () -> ui.text("x", 0, 0, 0, WHITE));
        assertThrows(IllegalArgumentException.class, () -> ui.text("x", 0, 0, -1, WHITE));
        assertThrows(IllegalArgumentException.class,
                () -> ui.text("x", 0, 0, Float.NaN, WHITE));
    }

    @Test
    void rejectsNonPositiveSizes() {
        Ui ui = new Ui();

        assertThrows(IllegalArgumentException.class, () -> ui.rect(0, 0, 0, 10, WHITE));
        assertThrows(IllegalArgumentException.class, () -> ui.rect(0, 0, 10, -1, WHITE));
        assertThrows(IllegalArgumentException.class,
                () -> ui.image(TEXTURE, 0, 0, Float.POSITIVE_INFINITY, 10, WHITE));
    }

    @Test
    void rejectsColorsOutsideUnitRange() {
        Ui ui = new Ui();

        assertThrows(IllegalArgumentException.class,
                () -> ui.text("x", 0, 0, 1, new Vec4(2, 0, 0, 1)));
        assertThrows(IllegalArgumentException.class,
                () -> ui.rect(0, 0, 10, 10, new Vec4(0, 0, 0, -0.1f)));
    }

    @Test
    void rejectsNullTexture() {
        Ui ui = new Ui();

        assertThrows(NullPointerException.class,
                () -> ui.image(null, 0, 0, 10, 10, WHITE));
    }
}
