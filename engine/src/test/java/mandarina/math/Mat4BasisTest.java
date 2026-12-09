package mandarina.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Mat4BasisTest {

    @Test
    void basisBuildsColumnsAndTranslation() {
        Mat4 matrix = Mat4.basis(
                new Vec3(2, 0, 0),
                new Vec3(0, 3, 0),
                new Vec3(0, 0, 4),
                new Vec3(5, 6, 7)
        );

        assertEquals(new Vec3(5, 6, 7), matrix.transformPoint(Vec3.ZERO));
        assertEquals(new Vec3(2, 0, 0), matrix.transformDirection(new Vec3(1, 0, 0)));
        assertEquals(new Vec3(0, 3, 0), matrix.transformDirection(new Vec3(0, 1, 0)));
        assertEquals(new Vec3(0, 0, 4), matrix.transformDirection(new Vec3(0, 0, 1)));
    }

    @Test
    void basisRejectsNullAxes() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> Mat4.basis(null, Vec3.UP, Vec3.ONE, Vec3.ZERO));
    }
}
