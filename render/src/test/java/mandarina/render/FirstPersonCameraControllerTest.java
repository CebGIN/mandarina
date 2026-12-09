package mandarina.render;

import mandarina.core.Engine;
import mandarina.core.EngineConfig;
import mandarina.input.FakeInputSource;
import mandarina.input.Input;
import mandarina.input.InputMap;
import mandarina.input.Key;
import mandarina.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FirstPersonCameraControllerTest {

    @Test
    void startsFromTheCurrentCameraAndLooksWithTheMouse() {
        FakeInputSource source = new FakeInputSource();
        Input input = new Input(source, InputMap.empty());
        Camera camera = new Camera();
        Engine engine = engineWith(camera, input);
        FirstPersonCameraController controller = new FirstPersonCameraController();
        engine.install(controller);

        engine.start();
        try {
            assertEquals(camera.position(), controller.position());
            assertEquals(0, controller.yaw(), 1e-6);
            assertEquals(0, controller.pitch(), 1e-6);

            source.mouseDelta(100, 0);
            engine.tick(0.016);

            assertTrue(camera.forward().x() > 0);
            assertEquals(controller.position(), camera.position());
        } finally {
            engine.stop();
        }
    }

    @Test
    void clampsThePitch() {
        FakeInputSource source = new FakeInputSource();
        Input input = new Input(source, InputMap.empty());
        Camera camera = new Camera();
        Engine engine = engineWith(camera, input);
        FirstPersonCameraController controller = new FirstPersonCameraController();
        engine.install(controller);

        engine.start();
        try {
            source.mouseDelta(0, -1_000_000);
            engine.tick(0.016);

            assertTrue(controller.pitch() <= (float) Math.toRadians(89) + 1e-5);
            assertTrue(controller.forward().y() > 0);
        } finally {
            engine.stop();
        }
    }

    @Test
    void movesWithConfiguredActionsWhenSpeedIsSet() {
        FakeInputSource source = new FakeInputSource();
        InputMap map = InputMap.builder()
                .bind("forward", Key.W)
                .bind("back", Key.S)
                .bind("left", Key.A)
                .bind("right", Key.D)
                .build();
        Input input = new Input(source, map);
        Camera camera = new Camera();
        Engine engine = engineWith(camera, input);
        FirstPersonCameraController controller = new FirstPersonCameraController().setMoveSpeed(4);
        engine.install(controller);

        engine.start();
        try {
            source.keyDown(Key.W);
            engine.tick(1.0);

            assertEquals(0, camera.position().x(), 1e-5);
            assertEquals(0, camera.position().y(), 1e-5);
            assertEquals(1, camera.position().z(), 1e-5);
        } finally {
            engine.stop();
        }
    }

    @Test
    void doesNotMoveWhilePaused() {
        FakeInputSource source = new FakeInputSource();
        InputMap map = InputMap.builder()
                .bind("forward", Key.W)
                .bind("back", Key.S)
                .bind("left", Key.A)
                .bind("right", Key.D)
                .build();
        Input input = new Input(source, map);
        Camera camera = new Camera();
        Engine engine = engineWith(camera, input);
        FirstPersonCameraController controller = new FirstPersonCameraController().setMoveSpeed(4);
        engine.install(controller);

        engine.start();
        try {
            engine.pause();
            source.keyDown(Key.W);
            engine.tick(1.0);

            assertEquals(new Vec3(0, 0, 5), camera.position());
        } finally {
            engine.stop();
        }
    }

    @Test
    void disabledControllerLeavesTheCameraAlone() {
        FakeInputSource source = new FakeInputSource();
        Input input = new Input(source, InputMap.empty());
        Camera camera = new Camera();
        Engine engine = engineWith(camera, input);
        FirstPersonCameraController controller = new FirstPersonCameraController().setEnabled(false);
        engine.install(controller);

        engine.start();
        try {
            Vec3 before = camera.position();
            Vec3 beforeTarget = camera.target();

            source.mouseDelta(500, 300);
            engine.tick(0.016);

            assertEquals(before, camera.position());
            assertEquals(beforeTarget, camera.target());
        } finally {
            engine.stop();
        }
    }

    @Test
    void syncFromCameraCopiesTheCurrentDirection() {
        FakeInputSource source = new FakeInputSource();
        Input input = new Input(source, InputMap.empty());
        Camera camera = new Camera();
        camera.lookAt(Vec3.ZERO, new Vec3(1, 0, 0));
        Engine engine = engineWith(camera, input);
        FirstPersonCameraController controller = new FirstPersonCameraController();
        engine.install(controller);

        engine.start();
        try {
            controller.syncFromCamera();

            assertEquals(Vec3.ZERO, controller.position());
            assertEquals((float) Math.PI / 2, controller.yaw(), 1e-5);
            assertEquals(0, controller.pitch(), 1e-5);
        } finally {
            engine.stop();
        }
    }

    private static Engine engineWith(Camera camera, Input input) {
        Engine engine = new Engine(EngineConfig.defaults());
        engine.services().register(Camera.class, camera);
        engine.services().register(Input.class, input);
        return engine;
    }
}
