package mandarina.render;

import mandarina.math.Mat4;
import mandarina.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CameraTest {

    @Test
    void defaultCameraLooksAtTheOrigin() {
        Camera camera = new Camera();

        assertEquals(new Vec3(0, 0, 5), camera.position());
        assertEquals(Vec3.ZERO, camera.target());

        Vec3 originInView = camera.view().transformPoint(Vec3.ZERO);
        assertEquals(0, originInView.x(), 1e-5);
        assertEquals(0, originInView.y(), 1e-5);
        assertEquals(-5, originInView.z(), 1e-5);
    }

    @Test
    void lookAtUpdatesPositionAndTarget() {
        Camera camera = new Camera();

        camera.lookAt(new Vec3(1, 2, 3), new Vec3(1, 2, 0));

        assertEquals(new Vec3(1, 2, 3), camera.position());
        assertEquals(new Vec3(1, 2, 0), camera.target());
        assertEquals(0, camera.forward().x(), 1e-5);
        assertEquals(0, camera.forward().y(), 1e-5);
        assertEquals(-1, camera.forward().z(), 1e-5);
        assertEquals(1, camera.right().x(), 1e-5);
        assertEquals(0, camera.right().y(), 1e-5);
        assertEquals(0, camera.right().z(), 1e-5);
    }

    @Test
    void projectionUsesTheConfiguredFieldOfViewAndPlanes() {
        Camera camera = new Camera();
        camera.setFovY((float) Math.toRadians(45));
        camera.setNear(0.5f);
        camera.setFar(100);

        Mat4 projection = camera.projection(16f / 9f);

        float f = (float) (1.0 / Math.tan(Math.toRadians(45) / 2.0));
        assertEquals(f / (16f / 9f), projection.get(0, 0), 1e-6);
        assertEquals(f, projection.get(1, 1), 1e-6);
        assertEquals((float) Math.toRadians(45), camera.fovY(), 1e-6);
        assertEquals(0.5f, camera.near());
        assertEquals(100, camera.far());
    }

    @Test
    void rejectsInvalidParameters() {
        Camera camera = new Camera();

        assertThrows(IllegalArgumentException.class, () -> camera.setFovY(0));
        assertThrows(IllegalArgumentException.class, () -> camera.setFovY((float) Math.PI));
        assertThrows(IllegalArgumentException.class, () -> camera.setNear(0));
        assertThrows(IllegalArgumentException.class, () -> camera.setNear(400));
        assertThrows(IllegalArgumentException.class, () -> camera.setFar(0.05f));
        assertThrows(IllegalArgumentException.class, () -> camera.projection(0));
        assertThrows(IllegalArgumentException.class, () -> camera.setUp(Vec3.ZERO));
    }

    @Test
    void lookingAtItsOwnPositionFailsWhenBuildingTheView() {
        Camera camera = new Camera();
        camera.setTarget(camera.position());

        assertThrows(IllegalStateException.class, camera::view);
    }
}
