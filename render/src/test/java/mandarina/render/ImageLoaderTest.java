package mandarina.render;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ImageLoaderTest {

    @Test
    void loadsPngAndFlipsItVertically() throws IOException {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
        // Fila superior de la imagen: rojo, verde.
        image.setRGB(0, 0, argb(255, 0, 0, 255));
        image.setRGB(1, 0, argb(0, 255, 0, 255));
        // Fila inferior: azul, blanco.
        image.setRGB(0, 1, argb(0, 0, 255, 255));
        image.setRGB(1, 1, argb(255, 255, 255, 255));

        TextureData texture = ImageLoader.load(new ByteArrayInputStream(toPng(image)));

        assertEquals(2, texture.width());
        assertEquals(2, texture.height());
        // En OpenGL la fila 0 es la inferior: azul y blanco.
        assertPixel(texture, 0, 0, 0, 0, 255);
        assertPixel(texture, 1, 0, 255, 255, 255);
        // La fila 1 es la superior original: rojo y verde.
        assertPixel(texture, 0, 1, 255, 0, 0);
        assertPixel(texture, 1, 1, 0, 255, 0);
    }

    @Test
    void preservesAlpha() throws IOException {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, argb(10, 20, 30, 40));

        TextureData texture = ImageLoader.load(new ByteArrayInputStream(toPng(image)));

        assertEquals(10, unsigned(texture, 0, 0));
        assertEquals(20, unsigned(texture, 1, 0));
        assertEquals(30, unsigned(texture, 2, 0));
        assertEquals(40, unsigned(texture, 3, 0));
    }

    @Test
    void rejectsStreamsThatAreNotImages() {
        assertThrows(AssetException.class,
                () -> ImageLoader.load(new ByteArrayInputStream("no soy una imagen".getBytes())));
    }

    private static byte[] toPng(BufferedImage image) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    private static int argb(int r, int g, int b, int a) {
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static void assertPixel(TextureData texture, int x, int y, int r, int g, int b) {
        int offset = (y * texture.width() + x) * 4;
        byte[] data = texture.rgba();
        assertEquals(r, data[offset] & 0xFF);
        assertEquals(g, data[offset + 1] & 0xFF);
        assertEquals(b, data[offset + 2] & 0xFF);
    }

    private static int unsigned(TextureData texture, int component, int index) {
        return texture.rgba()[index * 4 + component] & 0xFF;
    }
}
