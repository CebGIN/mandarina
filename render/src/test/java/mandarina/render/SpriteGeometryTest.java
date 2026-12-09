package mandarina.render;

import mandarina.math.Mat4;
import mandarina.math.Transform;
import mandarina.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpriteGeometryTest {

    private static final float EPS = 1e-5f;

    private final TextureData texture = TextureData.solid(1, 1, Vec3.ONE);

    @Test
    void facingCameraBuildsAnOrthonormalBillboardOfTheRequestedSize() {
        Camera camera = new Camera();
        Sprite sprite = new Sprite(texture, 2, 4);
        Mat4 spatial = Mat4.translation(new Vec3(2, 3, 4));

        Mat4 matrix = SpriteGeometry.matrixFor(sprite, spatial, camera);

        assertVec(new Vec3(2, 3, 4), matrix.transformPoint(Vec3.ZERO));
        assertVec(new Vec3(2, 0, 0), matrix.transformDirection(new Vec3(1, 0, 0)));
        assertVec(new Vec3(0, 4, 0), matrix.transformDirection(new Vec3(0, 1, 0)));
        assertVec(new Vec3(0, 0, 1), matrix.transformDirection(new Vec3(0, 0, 1)));
    }

    @Test
    void cylindricalKeepsTheWorldUpEvenWhenTheCameraPitches() {
        Camera camera = new Camera();
        camera.lookAt(new Vec3(0, 5, 5), Vec3.ZERO);
        Sprite sprite = new Sprite(texture, 2, 4, Vec3.ONE, 0, BillboardMode.CYLINDRICAL);
        Mat4 spatial = Mat4.translation(new Vec3(1, 0, 0));

        Mat4 matrix = SpriteGeometry.matrixFor(sprite, spatial, camera);

        Vec3 xAxis = matrix.transformDirection(new Vec3(1, 0, 0));
        Vec3 yAxis = matrix.transformDirection(new Vec3(0, 1, 0));
        assertVec(new Vec3(0, 4, 0), yAxis);
        assertEquals(0, xAxis.y(), EPS);

        Sprite facing = sprite.withMode(BillboardMode.FACING_CAMERA);
        Vec3 facingUp = SpriteGeometry.matrixFor(facing, spatial, camera)
                .transformDirection(new Vec3(0, 1, 0));
        assertTrue(facingUp.y() < yAxis.y());
    }

    @Test
    void fixedModeUsesTheRotationOfTheSpatialTransform() {
        Camera camera = new Camera();
        Sprite sprite = new Sprite(texture, 2, 3, Vec3.ONE, 0, BillboardMode.FIXED);
        Transform transform = new Transform(
                new Vec3(1, 2, 3),
                new Vec3(0, (float) Math.PI / 2, 0),
                Vec3.ONE
        );

        Mat4 matrix = SpriteGeometry.matrixFor(sprite, transform.toMatrix(), camera);

        assertVec(new Vec3(1, 2, 3), matrix.transformPoint(Vec3.ZERO));
        assertVec(new Vec3(0, 0, -2), matrix.transformDirection(new Vec3(1, 0, 0)));
        assertVec(new Vec3(0, 3, 0), matrix.transformDirection(new Vec3(0, 1, 0)));
        assertVec(new Vec3(1, 0, 0), matrix.transformDirection(new Vec3(0, 0, 1)));
    }

    private static void assertVec(Vec3 expected, Vec3 actual) {
        assertEquals(expected.x(), actual.x(), EPS);
        assertEquals(expected.y(), actual.y(), EPS);
        assertEquals(expected.z(), actual.z(), EPS);
    }
}
