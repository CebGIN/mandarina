package mandarina.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

class TransformTest {

    @Test
    void copyIsIndependent() {
        Transform original = new Transform(new Vec3(1, 2, 3), new Vec3(0.1f, 0.2f, 0.3f), new Vec3(2, 3, 4));

        Transform copy = original.copy();
        original.position = new Vec3(9, 9, 9);

        assertNotSame(original.position, copy.position);
        assertEquals(new Vec3(1, 2, 3), copy.position);
        assertEquals(new Vec3(0.1f, 0.2f, 0.3f), copy.rotation);
        assertEquals(new Vec3(2, 3, 4), copy.scale);
    }

    @Test
    void lerpInterpolatesPositionRotationAndScale() {
        Transform from = new Transform(new Vec3(0, 0, 0), new Vec3(0, 0, 0), new Vec3(1, 1, 1));
        Transform to = new Transform(new Vec3(10, 20, 30), new Vec3(1, 2, 3), new Vec3(2, 3, 4));

        Transform middle = Transform.lerp(from, to, 0.5f);

        assertEquals(new Vec3(5, 10, 15), middle.position);
        assertEquals(new Vec3(0.5f, 1, 1.5f), middle.rotation);
        assertEquals(new Vec3(1.5f, 2, 2.5f), middle.scale);
    }

    @Test
    void lerpClampsTheFactorToTheUnitRange() {
        Transform from = new Transform(new Vec3(0, 0, 0));
        Transform to = new Transform(new Vec3(10, 0, 0));

        assertEquals(new Vec3(0, 0, 0), Transform.lerp(from, to, -2).position);
        assertEquals(new Vec3(10, 0, 0), Transform.lerp(from, to, 2).position);
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> Transform.lerp(from, to, Float.NaN));
    }
}
