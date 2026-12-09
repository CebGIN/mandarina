package demo;

import mandarina.core.Engine;
import mandarina.core.EngineConfig;
import mandarina.input.Input;
import mandarina.input.InputMap;
import mandarina.input.InputSource;
import mandarina.input.Key;
import mandarina.input.MouseButton;
import mandarina.render.Camera;
import mandarina.render.FirstPersonCameraController;
import mandarina.render.OrbitCameraController;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DemoCameraModeTest {

    @Test
    void togglesBetweenOrbitAndFirstPersonAndCapturesTheCursor() {
        FakeInputSource source = new FakeInputSource();
        InputMap map = InputMap.builder().bind("camera.toggle", Key.C).build();
        Input input = new Input(source, map);
        Camera camera = new Camera();

        OrbitCameraController orbit = new OrbitCameraController().setDistance(12);
        FirstPersonCameraController firstPerson = new FirstPersonCameraController().setEnabled(false);

        Engine engine = new Engine(EngineConfig.defaults());
        engine.services().register(Camera.class, camera);
        engine.services().register(Input.class, input);
        engine.install(orbit);
        engine.install(firstPerson);
        engine.install(new DemoCameraMode(orbit, firstPerson));

        engine.start();
        try {
            assertTrue(orbit.isEnabled());
            assertFalse(firstPerson.isEnabled());
            assertFalse(source.isCursorCaptured());

            source.keyDown(Key.C);
            engine.tick(0.016);

            assertFalse(orbit.isEnabled());
            assertTrue(firstPerson.isEnabled());
            assertTrue(source.isCursorCaptured());

            source.endFrame();
            source.keyDown(Key.C);
            engine.tick(0.016);

            assertTrue(orbit.isEnabled());
            assertFalse(firstPerson.isEnabled());
            assertFalse(source.isCursorCaptured());
        } finally {
            engine.stop();
        }
    }

    private static final class FakeInputSource implements InputSource {

        private final Set<Key> keysDown = EnumSet.noneOf(Key.class);
        private final Set<Key> keysPressed = EnumSet.noneOf(Key.class);
        private boolean cursorCaptured;

        FakeInputSource keyDown(Key key) {
            keysDown.add(key);
            keysPressed.add(key);
            return this;
        }

        void endFrame() {
            keysPressed.clear();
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
            return false;
        }

        @Override
        public boolean wasMousePressed(MouseButton button) {
            return false;
        }

        @Override
        public boolean wasMouseReleased(MouseButton button) {
            return false;
        }

        @Override
        public float mouseX() {
            return 0;
        }

        @Override
        public float mouseY() {
            return 0;
        }

        @Override
        public float mouseDeltaX() {
            return 0;
        }

        @Override
        public float mouseDeltaY() {
            return 0;
        }

        @Override
        public float scrollDelta() {
            return 0;
        }

        @Override
        public void setCursorCaptured(boolean captured) {
            cursorCaptured = captured;
        }

        @Override
        public boolean isCursorCaptured() {
            return cursorCaptured;
        }
    }
}
