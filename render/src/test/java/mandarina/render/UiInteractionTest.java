package mandarina.render;

import mandarina.math.Vec4;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiInteractionTest {

    private static final UiId BUTTON = UiId.of("test.button");
    private static final UiId OTHER = UiId.of("test.other");
    private static final UiRect RECT = new UiRect(10, 10, 100, 40);

    @Test
    void hoversPressesAndClicksOnRelease() {
        Ui ui = new Ui();

        ui.beginFrame(mouse(50, 20, false, false, false));
        UiInteraction hover = ui.interact(BUTTON, RECT);
        assertTrue(hover.hovered());
        assertFalse(hover.clicked());

        ui.beginFrame(mouse(50, 20, true, true, false));
        UiInteraction press = ui.interact(BUTTON, RECT);
        assertTrue(press.hovered());
        assertTrue(press.pressed());
        assertTrue(press.focused());
        assertTrue(ui.wantsMouse());

        ui.beginFrame(mouse(50, 20, true, false, false));
        UiInteraction hold = ui.interact(BUTTON, RECT);
        assertTrue(hold.held());
        assertFalse(hold.clicked());

        ui.beginFrame(mouse(50, 20, false, false, true));
        UiInteraction release = ui.interact(BUTTON, RECT);
        assertTrue(release.released());
        assertTrue(release.clicked());
    }

    @Test
    void releasingOutsideDoesNotClick() {
        Ui ui = new Ui();

        ui.beginFrame(mouse(50, 20, true, true, false));
        ui.interact(BUTTON, RECT);

        ui.beginFrame(mouse(500, 500, false, false, true));
        UiInteraction release = ui.interact(BUTTON, RECT);

        assertTrue(release.released());
        assertFalse(release.clicked());
    }

    @Test
    void capturedCursorIgnoresMouse() {
        Ui ui = new Ui();
        UiInput captured = new UiInput(50, 20, true, true, false,
                false, false, false, false,
                false, false, false, false, true);

        ui.beginFrame(captured);
        UiInteraction hit = ui.interact(BUTTON, RECT);

        assertFalse(hit.hovered());
        assertFalse(hit.pressed());
        assertFalse(hit.clicked());
    }

    @Test
    void tabMovesFocusInDeclarationOrder() {
        Ui ui = new Ui();

        ui.beginFrame(UiInput.NONE);
        ui.interact(BUTTON, RECT);
        ui.interact(OTHER, new UiRect(200, 10, 100, 40));

        ui.beginFrame(keyboard(true, false, false, false, false, false));
        assertTrue(ui.interact(BUTTON, RECT).focused());
        assertFalse(ui.interact(OTHER, new UiRect(200, 10, 100, 40)).focused());

        ui.beginFrame(keyboard(true, false, false, false, false, false));
        assertFalse(ui.interact(BUTTON, RECT).focused());
        assertTrue(ui.interact(OTHER, new UiRect(200, 10, 100, 40)).focused());
    }

    @Test
    void shiftTabMovesFocusBackwards() {
        Ui ui = new Ui();

        ui.beginFrame(UiInput.NONE);
        ui.interact(BUTTON, RECT);
        ui.interact(OTHER, new UiRect(200, 10, 100, 40));

        ui.beginFrame(keyboard(true, true, false, false, false, false));
        assertFalse(ui.interact(BUTTON, RECT).focused());
        assertTrue(ui.interact(OTHER, new UiRect(200, 10, 100, 40)).focused());
    }

    @Test
    void enterActivatesFocusedWidget() {
        Ui ui = new Ui();

        ui.beginFrame(UiInput.NONE);
        ui.interact(BUTTON, RECT);
        ui.focus(BUTTON);

        ui.beginFrame(keyboard(false, false, true, false, false, false));
        UiInteraction hit = ui.interact(BUTTON, RECT);

        assertTrue(hit.clicked());
        assertTrue(hit.pressed());
    }

    @Test
    void modalCapturesMouseAndKeyboard() {
        Ui ui = new Ui();

        ui.beginFrame(UiInput.NONE);
        ui.modal(true);

        assertTrue(ui.wantsMouse());
        assertTrue(ui.wantsKeyboard());

        ui.beginFrame(UiInput.NONE);
        assertFalse(ui.wantsMouse());
        assertFalse(ui.wantsKeyboard());
    }

    @Test
    void disabledWidgetDoesNotRespond() {
        Ui ui = new Ui();

        ui.beginFrame(mouse(50, 20, true, true, false));
        UiInteraction hit = ui.interact(BUTTON, RECT, false);

        assertFalse(hit.hovered());
        assertFalse(hit.pressed());
        assertFalse(hit.focused());
    }

    @Test
    void sliderFollowsMouseAndKeyboard() {
        Ui ui = new Ui();
        UiRect slider = new UiRect(0, 0, 100, 20);

        ui.beginFrame(mouse(75, 10, true, true, false));
        assertEquals(7.5f, ui.slider(BUTTON, slider, 0, 0, 10), 1e-6f);

        ui.beginFrame(mouse(25, 10, true, false, false));
        assertEquals(2.5f, ui.slider(BUTTON, slider, 7.5f, 0, 10), 1e-6f);

        ui.beginFrame(mouse(500, 500, false, false, true));
        ui.slider(BUTTON, slider, 2.5f, 0, 10);
        ui.focus(BUTTON);

        ui.beginFrame(keyboard(false, false, false, false, false, true));
        assertEquals(3.0f, ui.slider(BUTTON, slider, 2.5f, 0, 10), 1e-6f);
    }

    @Test
    void toggleReturnsNewValue() {
        Ui ui = new Ui();
        UiRect rect = new UiRect(0, 0, 100, 30);

        ui.beginFrame(mouse(50, 15, true, true, false));
        assertTrue(ui.toggle(BUTTON, rect, "SONIDO", true));

        ui.beginFrame(mouse(50, 15, false, false, true));
        assertFalse(ui.toggle(BUTTON, rect, "SONIDO", true));
    }

    @Test
    void widgetsTolerateEmptyAndThickGeometry() {
        Ui ui = new Ui();
        Vec4 white = new Vec4(1, 1, 1, 1);

        ui.beginFrame(UiInput.NONE);
        ui.border(new UiRect(0, 0, 10, 10), white, 20);
        ui.progressBar(new UiRect(0, 0, 100, 10), 0, 0, 100);
        ui.slider(BUTTON, new UiRect(0, 0, 100, 10), 0, 0, 100);
        assertFalse(ui.button(OTHER, new UiRect(0, 0, 0, 0), "X"));
    }

    private static UiInput mouse(float x, float y, boolean down, boolean pressed, boolean released) {
        return new UiInput(x, y, down, pressed, released,
                false, false, false, false,
                false, false, false, false, false);
    }

    private static UiInput keyboard(boolean tab, boolean shift, boolean enter, boolean space,
                                    boolean left, boolean right) {
        return new UiInput(0, 0, false, false, false,
                left, right, false, false,
                tab, shift, enter, space, false);
    }
}
