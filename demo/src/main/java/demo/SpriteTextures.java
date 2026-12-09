package demo;

import mandarina.math.Vec3;
import mandarina.render.TextureData;

import java.util.ArrayList;
import java.util.List;

/**
 * Texturas procedurales para la demo de sprites. No son assets de un juego
 * concreto: solo un disco que pulsa para comprobar animación y transparencia.
 */
public final class SpriteTextures {

    private static final int SIZE = 32;
    private static final int FRAMES = 6;

    private SpriteTextures() {
    }

    /**
     * @return fotogramas de un disco pulsante con borde suave
     */
    public static List<TextureData> pulseFrames() {
        List<TextureData> frames = new ArrayList<>(FRAMES);
        for (int frame = 0; frame < FRAMES; frame++) {
            float wave = (float) Math.sin(frame * Math.PI / (FRAMES - 1));
            float radius = 0.55f + 0.30f * wave;
            Vec3 inner = new Vec3(1.0f, 0.88f - 0.18f * wave, 0.42f + 0.18f * wave);
            Vec3 outer = new Vec3(0.92f, 0.28f, 0.16f);
            frames.add(disc(radius, inner, outer, 0.95f));
        }
        return List.copyOf(frames);
    }

    private static TextureData disc(float radius, Vec3 inner, Vec3 outer, float opacity) {
        byte[] rgba = new byte[SIZE * SIZE * 4];
        float center = (SIZE - 1) * 0.5f;
        float scale = SIZE * 0.5f;

        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                float dx = (x - center) / scale;
                float dy = (y - center) / scale;
                float distance = (float) Math.sqrt(dx * dx + dy * dy);
                float alpha = clamp((radius - distance) / 0.06f, 0, 1) * opacity;
                if (alpha <= 0) {
                    continue;
                }
                Vec3 color = inner.lerp(outer, clamp(distance / radius, 0, 1));
                int index = (y * SIZE + x) * 4;
                rgba[index] = channel(color.x());
                rgba[index + 1] = channel(color.y());
                rgba[index + 2] = channel(color.z());
                rgba[index + 3] = channel(alpha);
            }
        }
        return new TextureData(SIZE, SIZE, rgba);
    }

    private static byte channel(float value) {
        return (byte) Math.round(clamp(value, 0, 1) * 255f);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
