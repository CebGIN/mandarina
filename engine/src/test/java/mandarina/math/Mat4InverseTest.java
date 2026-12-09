package mandarina.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Mat4InverseTest {

    private static final float EPS = 1e-4f;

    @Test
    void inverseMultipliesBackToIdentity() {
        Mat4 model = Mat4.translation(new Vec3(3, -2, 5))
                .multiply(Mat4.rotationY(0.7f))
                .multiply(Mat4.rotationX(-0.3f))
                .multiply(Mat4.scale(new Vec3(2, 0.5f, 1.5f)));

        Mat4 identity = model.multiply(model.inverse());

        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                float expected = row == col ? 1 : 0;
                assertEquals(expected, identity.get(row, col), EPS,
                        "identidad en (" + row + ", " + col + ")");
            }
        }
    }

    @Test
    void inverseRoundTripsPoints() {
        Mat4 model = Mat4.translation(new Vec3(1, 2, 3))
                .multiply(Mat4.rotationZ(0.4f))
                .multiply(Mat4.scale(new Vec3(1.5f, 2f, 0.75f)));
        Vec3 point = new Vec3(1.2f, -0.7f, 2.1f);

        Vec3 world = model.transformPoint(point);
        Vec3 back = model.inverse().transformPoint(world);

        assertEquals(point.x(), back.x(), EPS);
        assertEquals(point.y(), back.y(), EPS);
        assertEquals(point.z(), back.z(), EPS);
    }

    @Test
    void transposeSwapsRowsAndColumns() {
        Mat4 matrix = Mat4.translation(new Vec3(1, 2, 3)).multiply(Mat4.rotationY(0.3f));
        Mat4 transpose = matrix.transpose();

        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                assertEquals(matrix.get(row, col), transpose.get(col, row), EPS);
            }
        }
    }

    @Test
    void inverseTransposeKeepsNormalsPerpendicular() {
        Mat4 model = Mat4.rotationZ(0.6f).multiply(Mat4.scale(new Vec3(3f, 0.5f, 1f)));
        Vec3 tangent = model.transformDirection(new Vec3(1, 0, 0)).normalize();
        Vec3 normal = new Vec3(0, 1, 0).transformNormal(model.inverseTranspose());

        assertEquals(0, tangent.dot(normal), EPS);
    }

    @Test
    void singularMatrixCannotBeInverted() {
        assertThrows(IllegalArgumentException.class,
                () -> Mat4.scale(new Vec3(0, 1, 1)).inverse());
    }
}
