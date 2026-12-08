package mandarina.render;

import mandarina.math.Vec3;

import java.util.Arrays;

/**
 * Píxeles de una textura en CPU, en formato RGBA de 8 bits.
 *
 * <p>La orientación es la de OpenGL: la primera fila de {@code rgba} es la
 * parte inferior de la imagen. {@link ImageLoader} ya aplica el volteo vertical
 * al leer PNG/JPEG, así que el renderer no tiene que hacerlo.
 */
public final class TextureData {

    private final int width;
    private final int height;
    private final byte[] rgba;

    public TextureData(int width, int height, byte[] rgba) {
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("La textura debe medir al menos 1x1, recibido "
                    + width + "x" + height);
        }
        if (rgba == null || rgba.length != width * height * 4) {
            throw new IllegalArgumentException("Se esperaban " + (width * height * 4)
                    + " bytes RGBA, recibido " + (rgba == null ? "null" : rgba.length));
        }
        this.width = width;
        this.height = height;
        this.rgba = Arrays.copyOf(rgba, rgba.length);
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /** @return una copia de los píxeles RGBA, de abajo hacia arriba */
    public byte[] rgba() {
        return Arrays.copyOf(rgba, rgba.length);
    }

    /** Textura de un color sólido; útil para el material sin textura. */
    public static TextureData solid(int width, int height, Vec3 color) {
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("La textura debe medir al menos 1x1");
        }
        int r = channel(color.x());
        int g = channel(color.y());
        int b = channel(color.z());
        byte[] data = new byte[width * height * 4];
        for (int i = 0; i < data.length; i += 4) {
            data[i] = (byte) r;
            data[i + 1] = (byte) g;
            data[i + 2] = (byte) b;
            data[i + 3] = (byte) 255;
        }
        return new TextureData(width, height, data);
    }

    private static int channel(float value) {
        return Math.round(Math.max(0f, Math.min(1f, value)) * 255f);
    }
}
