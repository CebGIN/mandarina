package mandarina.render;

import mandarina.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpriteAnimationTest {

    private final TextureData a = TextureData.solid(1, 1, new Vec3(1, 0, 0));
    private final TextureData b = TextureData.solid(1, 1, new Vec3(0, 1, 0));
    private final TextureData c = TextureData.solid(1, 1, new Vec3(0, 0, 1));
    private final List<TextureData> frames = List.of(a, b, c);

    @Test
    void advancesFramesUsingTheFrameRate() {
        SpriteAnimation animation = new SpriteAnimation(frames, 10, true);

        animation.advance(0.24);

        assertEquals(2, animation.frameIndex());
        assertEquals(c, animation.currentFrame());
        assertFalse(animation.finished());
    }

    @Test
    void loopWrapsAround() {
        SpriteAnimation animation = new SpriteAnimation(frames, 10, true);

        animation.advance(0.35);

        assertEquals(0, animation.frameIndex());
        assertEquals(a, animation.currentFrame());
    }

    @Test
    void oneShotStopsAtTheLastFrame() {
        SpriteAnimation animation = new SpriteAnimation(frames, 10, false);

        animation.advance(1.0);

        assertEquals(2, animation.frameIndex());
        assertEquals(c, animation.currentFrame());
        assertTrue(animation.finished());

        animation.advance(5.0);
        assertEquals(c, animation.currentFrame());
    }

    @Test
    void singleFrameOneShotIsAlreadyFinished() {
        SpriteAnimation animation = new SpriteAnimation(List.of(a), 10, false);

        assertTrue(animation.finished());
        animation.advance(1.0);
        assertEquals(a, animation.currentFrame());

        animation.reset();
        assertFalse(animation.finished());
        animation.advance(0.1);
        assertTrue(animation.finished());
    }

    @Test
    void resetReturnsToTheBeginning() {
        SpriteAnimation animation = new SpriteAnimation(frames, 10, false);
        animation.advance(1.0);

        animation.reset();

        assertEquals(0, animation.frameIndex());
        assertEquals(a, animation.currentFrame());
        assertFalse(animation.finished());
    }

    @Test
    void rejectsInvalidConfiguration() {
        assertThrows(IllegalArgumentException.class, () -> new SpriteAnimation(List.of(), 10, true));
        assertThrows(IllegalArgumentException.class, () -> new SpriteAnimation(frames, 0, true));
        assertThrows(IllegalArgumentException.class, () -> new SpriteAnimation(frames, -1, true));

        SpriteAnimation animation = new SpriteAnimation(frames, 10, true);
        assertThrows(IllegalArgumentException.class, () -> animation.advance(-0.1));
        assertThrows(IllegalArgumentException.class, () -> animation.advance(Double.NaN));
    }
}
