package mandarina.render;

import mandarina.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SpriteTest {

    private final TextureData texture = TextureData.solid(1, 1, Vec3.ONE);

    @Test
    void defaultsToCameraFacingAndCenterLayer() {
        Sprite sprite = new Sprite(texture, 2, 3);

        assertEquals(texture, sprite.texture());
        assertEquals(2, sprite.width());
        assertEquals(3, sprite.height());
        assertEquals(Vec3.ONE, sprite.tint());
        assertEquals(0, sprite.layer());
        assertEquals(BillboardMode.FACING_CAMERA, sprite.mode());
    }

    @Test
    void withMethodsReturnCopies() {
        Sprite base = new Sprite(texture, 2, 3);
        TextureData other = TextureData.solid(1, 1, Vec3.ZERO);

        Sprite changed = base.withTexture(other)
                .withTint(new Vec3(0.5f, 0.6f, 0.7f))
                .withLayer(4)
                .withMode(BillboardMode.CYLINDRICAL);

        assertEquals(texture, base.texture());
        assertEquals(other, changed.texture());
        assertEquals(new Vec3(0.5f, 0.6f, 0.7f), changed.tint());
        assertEquals(4, changed.layer());
        assertEquals(BillboardMode.CYLINDRICAL, changed.mode());
    }

    @Test
    void rejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new Sprite(texture, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new Sprite(texture, 1, -1));
        assertThrows(IllegalArgumentException.class,
                () -> new Sprite(texture, 1, 1, new Vec3(2, 0, 0), 0, BillboardMode.FIXED));
        assertThrows(NullPointerException.class, () -> new Sprite(null, 1, 1));
    }
}
