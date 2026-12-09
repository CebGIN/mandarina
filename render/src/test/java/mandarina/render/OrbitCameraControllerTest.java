package mandarina.render;

import mandarina.core.Engine;
import mandarina.core.EngineConfig;
import mandarina.input.FakeInputSource;
import mandarina.input.Input;
import mandarina.input.InputMap;
import mandarina.input.MouseButton;
import mandarina.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrbitCameraControllerTest {

    @Test
    void dragOrbitsAndWheelZoomsTheGenericCamera() {
        FakeInputSource source = new FakeInputSource();
        Input input = new Input(source, InputMap.empty());
        Camera camera = new Camera();

        Engine engine = new Engine(EngineConfig.defaults());
        engine.services().register(Camera.class, camera);
        engine.services().register(Input.class, input);
        OrbitCameraController controller = new OrbitCameraController().setDistance(16);
        engine.install(controller);

        engine.start();
        try {
            Vec3 before = camera.position();
            assertEquals(Vec3.ZERO, camera.target());

            source.mouseDown(MouseButton.LEFT).mouseDelta(120, -40);
            engine.tick(0.016);

            assertNotEquals(before, camera.position());
            assertEquals(Vec3.ZERO, camera.target());

            source.endFrame();
            float distanceBefore = controller.distance();
            source.scroll(1);
            engine.tick(0.016);

            assertTrue(controller.distance() < distanceBefore);
            assertTrue(controller.position().sub(camera.position()).length() < 1e-5);
        } finally {
            engine.stop();
        }
    }

    @Test
    void mouseMovementWithoutTheButtonDoesNotRotate() {
        FakeInputSource source = new FakeInputSource();
        Input input = new Input(source, InputMap.empty());
        Camera camera = new Camera();

        Engine engine = new Engine(EngineConfig.defaults());
        engine.services().register(Camera.class, camera);
        engine.services().register(Input.class, input);
        OrbitCameraController controller = new OrbitCameraController().setDistance(10);
        engine.install(controller);

        engine.start();
        try {
            float yawBefore = controller.yaw();
            float pitchBefore = controller.pitch();

            source.mouseDelta(200, 100);
            engine.tick(0.016);

            assertEquals(yawBefore, controller.yaw());
            assertEquals(pitchBefore, controller.pitch());
        } finally {
            engine.stop();
        }
    }

    @Test
    void disabledControllerDoesNotMoveTheCamera() {
        FakeInputSource source = new FakeInputSource();
        Input input = new Input(source, InputMap.empty());
        Camera camera = new Camera();

        Engine engine = new Engine(EngineConfig.defaults());
        engine.services().register(Camera.class, camera);
        engine.services().register(Input.class, input);
        OrbitCameraController controller = new OrbitCameraController()
                .setDistance(10)
                .setEnabled(false);
        engine.install(controller);

        engine.start();
        try {
            Vec3 positionBefore = camera.position();
            Vec3 targetBefore = camera.target();

            source.mouseDown(MouseButton.LEFT).mouseDelta(200, 100);
            engine.tick(0.016);

            assertEquals(positionBefore, camera.position());
            assertEquals(targetBefore, camera.target());
        } finally {
            engine.stop();
        }
    }
}
