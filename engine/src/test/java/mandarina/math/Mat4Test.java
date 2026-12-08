package mandarina.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Mat4Test {

    private static final float EPS = 1e-5f;

    @Test
    void identityDoesNotChangePoints() {
        Vec3 point = new Vec3(1, 2, 3);
        assertEquals(point, Mat4.identity().transformPoint(point));
    }

    @Test
    void translationMovesPointsButNotDirections() {
        Mat4 matrix = Mat4.translation(new Vec3(1, 2, 3));

        assertEquals(new Vec3(2, 4, 6), matrix.transformPoint(new Vec3(1, 2, 3)));
        assertEquals(new Vec3(1, 0, 0), matrix.transformDirection(new Vec3(1, 0, 0)));
    }

    @Test
    void rotationYTurnsXIntoMinusZ() {
        Vec3 rotated = Mat4.rotationY((float) (Math.PI / 2)).transformPoint(new Vec3(1, 0, 0));

        assertEquals(0, rotated.x(), EPS);
        assertEquals(0, rotated.y(), EPS);
        assertEquals(-1, rotated.z(), EPS);
    }

    @Test
    void perspectiveHasTheExpectedShape() {
        Mat4 perspective = Mat4.perspective((float) Math.toRadians(60), 16f / 9f, 0.1f, 100f);

        assertEquals(-1, perspective.get(3, 2), EPS);
        assertEquals((float) (1.0 / Math.tan(Math.toRadians(60) / 2.0)) / (16f / 9f),
                perspective.get(0, 0), EPS);
        assertThrows(IllegalArgumentException.class,
                () -> Mat4.perspective(0, 1, 0.1f, 10f));
        assertThrows(IllegalArgumentException.class,
                () -> Mat4.perspective(1, 0, 0.1f, 10f));
    }

    @Test
    void lookAtPutsTheTargetAtMinusZ() {
        Mat4 view = Mat4.lookAt(new Vec3(0, 0, 5), Vec3.ZERO, Vec3.UP);
        Vec3 seen = view.transformPoint(Vec3.ZERO);

        assertEquals(0, seen.x(), EPS);
        assertEquals(0, seen.y(), EPS);
        assertEquals(-5, seen.z(), EPS);
    }

    @Test
    void multiplyAppliesTheRightHandMatrixFirst() {
        Mat4 translation = Mat4.translation(new Vec3(10, 0, 0));
        Mat4 scale = Mat4.scale(2f);

        Vec3 scaledThenMoved = translation.multiply(scale).transformPoint(new Vec3(1, 0, 0));
        Vec3 movedThenScaled = scale.multiply(translation).transformPoint(new Vec3(1, 0, 0));

        assertEquals(new Vec3(12, 0, 0), scaledThenMoved);
        assertEquals(new Vec3(22, 0, 0), movedThenScaled);
    }

    @Test
    void transformComposesTranslationRotationAndScale() {
        Transform transform = new Transform(new Vec3(1, 2, 3), Vec3.ZERO, new Vec3(2, 2, 2));
        Mat4 matrix = transform.toMatrix();

        Vec3 origin = matrix.transformPoint(Vec3.ZERO);
        Vec3 unitX = matrix.transformPoint(new Vec3(1, 0, 0));

        assertEquals(new Vec3(1, 2, 3), origin);
        assertEquals(new Vec3(3, 2, 3), unitX);
    }

    @Test
    void vectorsSupportTheUsualOperations() {
        Vec3 x = new Vec3(1, 0, 0);
        Vec3 y = new Vec3(0, 1, 0);

        assertEquals(new Vec3(0, 0, 1), x.cross(y));
        assertEquals(0, x.dot(y), EPS);
        assertEquals(1, new Vec3(3, 4, 0).normalize().length(), EPS);
        assertEquals(new Vec3(2, 4, 6), new Vec3(1, 2, 3).scale(2));
    }
}
