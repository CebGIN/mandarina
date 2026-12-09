package mandarina.render;

import java.util.List;
import java.util.Objects;

/**
 * Secuencia de texturas para un {@link Sprite}.
 *
 * <p>El componente guarda el fotograma actual y su tiempo acumulado. Un
 * {@link SpriteAnimationSystem} lo avanza a paso fijo y actualiza la textura del
 * sprite. La lista de fotogramas es inmutable y se puede compartir entre
 * entidades; cada entidad debe tener su propia animación porque el índice y el
 * tiempo son estado mutable.
 */
public final class SpriteAnimation {

    private final List<TextureData> frames;
    private final float framesPerSecond;
    private final boolean loop;

    private int frameIndex;
    private double elapsed;
    private boolean finished;

    /**
     * @param frames          fotogramas, al menos uno
     * @param framesPerSecond velocidad, mayor que cero
     * @param loop            si vuelve al primer fotograma al terminar
     */
    public SpriteAnimation(List<TextureData> frames, float framesPerSecond, boolean loop) {
        Objects.requireNonNull(frames, "frames");
        if (frames.isEmpty()) {
            throw new IllegalArgumentException("La animación necesita al menos un fotograma");
        }
        this.frames = List.copyOf(frames);
        if (!(framesPerSecond > 0) || !Float.isFinite(framesPerSecond)) {
            throw new IllegalArgumentException("Los FPS deben ser finitos y mayores que cero: "
                    + framesPerSecond);
        }
        this.framesPerSecond = framesPerSecond;
        this.loop = loop;
        this.finished = !loop && frames.size() == 1;
    }

    /** @return los fotogramas, en orden */
    public List<TextureData> frames() {
        return frames;
    }

    /** @return la velocidad en fotogramas por segundo */
    public float framesPerSecond() {
        return framesPerSecond;
    }

    /** @return {@code true} si vuelve al principio al terminar */
    public boolean loop() {
        return loop;
    }

    /** @return el índice del fotograma actual */
    public int frameIndex() {
        return frameIndex;
    }

    /** @return la textura del fotograma actual */
    public TextureData currentFrame() {
        return frames.get(frameIndex);
    }

    /** @return {@code true} si es una animación sin bucle y ya terminó */
    public boolean finished() {
        return finished;
    }

    /**
     * Avanza la animación.
     *
     * @param deltaSeconds tiempo transcurrido, no negativo
     */
    public void advance(double deltaSeconds) {
        if (!Double.isFinite(deltaSeconds) || deltaSeconds < 0) {
            throw new IllegalArgumentException("deltaSeconds debe ser finito y no negativo: "
                    + deltaSeconds);
        }
        if (frames.size() == 1) {
            finished = !loop;
            return;
        }
        if (deltaSeconds == 0 || finished) {
            return;
        }

        double frameDuration = 1.0 / framesPerSecond;
        double total = elapsed + deltaSeconds;
        int steps = (int) (total / frameDuration);
        if (steps <= 0) {
            elapsed = total;
            return;
        }

        elapsed = total - steps * frameDuration;
        int next = frameIndex + steps;
        if (loop) {
            frameIndex = next % frames.size();
            return;
        }
        if (next >= frames.size()) {
            frameIndex = frames.size() - 1;
            elapsed = 0;
            finished = true;
        } else {
            frameIndex = next;
        }
    }

    /** Vuelve al primer fotograma y reinicia el tiempo. */
    public void reset() {
        frameIndex = 0;
        elapsed = 0;
        finished = false;
    }
}
