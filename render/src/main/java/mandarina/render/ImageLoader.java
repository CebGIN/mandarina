package mandarina.render;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

/**
 * Carga PNG, JPEG, GIF o BMP con {@link ImageIO} del JDK.
 *
 * <p>No añade dependencias ni nativos. Convierte la imagen a RGBA de 8 bits y la
 * voltea verticalmente para que la fila 0 sea la inferior, que es la convención
 * de OpenGL y de las UV de los OBJ.
 */
public final class ImageLoader {

    private ImageLoader() {
    }

    public static TextureData load(InputStream input) {
        Objects.requireNonNull(input, "input");
        BufferedImage image;
        try {
            ImageIO.setUseCache(false);
            image = ImageIO.read(input);
        } catch (IOException e) {
            throw new AssetException("No se pudo leer la imagen: " + e.getMessage(), e);
        }
        if (image == null) {
            throw new AssetException("El archivo no es una imagen soportada por ImageIO (PNG, JPEG, GIF o BMP)");
        }

        int width = image.getWidth();
        int height = image.getHeight();
        byte[] rgba = new byte[width * height * 4];
        int cursor = 0;
        for (int y = height - 1; y >= 0; y--) {
            for (int x = 0; x < width; x++) {
                int argb = image.getRGB(x, y);
                rgba[cursor++] = (byte) ((argb >> 16) & 0xFF);
                rgba[cursor++] = (byte) ((argb >> 8) & 0xFF);
                rgba[cursor++] = (byte) (argb & 0xFF);
                rgba[cursor++] = (byte) ((argb >>> 24) & 0xFF);
            }
        }
        return new TextureData(width, height, rgba);
    }
}
