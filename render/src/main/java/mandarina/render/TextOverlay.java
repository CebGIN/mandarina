package mandarina.render;

import mandarina.math.Vec3;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.FloatBuffer;
import java.util.List;
import java.util.Locale;

/**
 * Texto 2D mínimo para el overlay de métricas.
 *
 * <p>Usa una fuente bitmap 5x7 incluida en el propio código y dibuja cada
 * píxel como un quad. No necesita texturas, fuentes externas ni librerías
 * adicionales. Está pensado para HUDs de depuración, no para texto de juego.
 */
public final class TextOverlay implements AutoCloseable {

    private static final int GLYPH_WIDTH = BitmapFont.GLYPH_WIDTH;
    private static final int GLYPH_HEIGHT = BitmapFont.GLYPH_HEIGHT;
    private static final int FLOATS_PER_VERTEX = 6;
    private static final int VERTICES_PER_QUAD = 6;

    private static final String VERTEX_SHADER = """
            #version 330 core
            layout(location = 0) in vec2 aPosition;
            layout(location = 1) in vec4 aColor;
            uniform vec2 uResolution;
            out vec4 vColor;
            void main() {
                vec2 clip = vec2(
                    aPosition.x / uResolution.x * 2.0 - 1.0,
                    1.0 - aPosition.y / uResolution.y * 2.0
                );
                gl_Position = vec4(clip, 0.0, 1.0);
                vColor = aColor;
            }
            """;

    private static final String FRAGMENT_SHADER = """
            #version 330 core
            in vec4 vColor;
            out vec4 fragColor;
            void main() {
                fragColor = vColor;
            }
            """;

    private final ShaderProgram shader;
    private final int vao;
    private final int vbo;
    private float[] vertices = new float[6 * 1024 * FLOATS_PER_VERTEX];
    private int vertexCount;
    private FloatBuffer uploadBuffer = BufferUtils.createFloatBuffer(6 * 1024);

    public TextOverlay() {
        shader = new ShaderProgram(VERTEX_SHADER, FRAGMENT_SHADER);
        vao = GL30.glGenVertexArrays();
        vbo = GL15.glGenBuffers();

        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER,
                (long) 6 * 1024 * FLOATS_PER_VERTEX * Float.BYTES, GL15.GL_DYNAMIC_DRAW);

        int stride = FLOATS_PER_VERTEX * Float.BYTES;
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, stride, 0L);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, stride, 2L * Float.BYTES);

        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    /**
     * Dibuja las líneas desde la esquina superior izquierda.
     *
     * @param width  ancho del framebuffer
     * @param height alto del framebuffer
     * @param lines  líneas de texto; se convierten a mayúsculas
     */
    public void draw(int width, int height, List<String> lines) {
        if (lines.isEmpty() || width <= 0 || height <= 0) {
            return;
        }
        vertexCount = 0;
        float scale = Math.max(1.5f, Math.min(3.0f, height / 420.0f));
        float x = 14;
        float y = 14;
        float lineHeight = (GLYPH_HEIGHT + 4) * scale;
        Vec3 color = new Vec3(0.94f, 0.96f, 0.99f);

        for (String line : lines) {
            addText(line, x, y, scale, color);
            y += lineHeight;
        }

        if (vertexCount == 0) {
            return;
        }

        int floats = vertexCount * FLOATS_PER_VERTEX;
        if (uploadBuffer.capacity() < floats) {
            uploadBuffer = BufferUtils.createFloatBuffer(floats);
        }
        uploadBuffer.clear();
        uploadBuffer.put(vertices, 0, floats);
        uploadBuffer.flip();

        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        shader.use();
        shader.set2f("uResolution", width, height);

        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, uploadBuffer, GL15.GL_DYNAMIC_DRAW);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, vertexCount);
        GL30.glBindVertexArray(0);

        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
    }

    private void addText(String text, float startX, float startY, float scale, Vec3 color) {
        float cursor = startX;
        for (char raw : text.toUpperCase(Locale.ROOT).toCharArray()) {
            if (raw >= 128) {
                cursor += (GLYPH_WIDTH + 1) * scale;
                continue;
            }
            int[] glyph = BitmapFont.glyph(raw);
            if (glyph == null) {
                cursor += (GLYPH_WIDTH + 1) * scale;
                continue;
            }
            for (int row = 0; row < GLYPH_HEIGHT; row++) {
                int bits = glyph[row];
                for (int col = 0; col < GLYPH_WIDTH; col++) {
                    if ((bits & (1 << (GLYPH_WIDTH - 1 - col))) != 0) {
                        addQuad(cursor + col * scale, startY + row * scale, scale, color);
                    }
                }
            }
            cursor += (GLYPH_WIDTH + 1) * scale;
        }
    }

    private void addQuad(float x, float y, float size, Vec3 color) {
        ensureCapacity(VERTICES_PER_QUAD);
        addVertex(x, y, color);
        addVertex(x + size, y, color);
        addVertex(x + size, y + size, color);
        addVertex(x, y, color);
        addVertex(x + size, y + size, color);
        addVertex(x, y + size, color);
    }

    private void addVertex(float x, float y, Vec3 color) {
        int index = vertexCount * FLOATS_PER_VERTEX;
        vertices[index] = x;
        vertices[index + 1] = y;
        vertices[index + 2] = color.x();
        vertices[index + 3] = color.y();
        vertices[index + 4] = color.z();
        vertices[index + 5] = 0.92f;
        vertexCount++;
    }

    private void ensureCapacity(int additionalVertices) {
        int required = (vertexCount + additionalVertices) * FLOATS_PER_VERTEX;
        if (required <= vertices.length) {
            return;
        }
        int capacity = vertices.length;
        while (capacity < required) {
            capacity *= 2;
        }
        float[] grown = new float[capacity];
        System.arraycopy(vertices, 0, grown, 0, vertices.length);
        vertices = grown;
    }

    @Override
    public void close() {
        GL15.glDeleteBuffers(vbo);
        GL30.glDeleteVertexArrays(vao);
        shader.close();
    }
}
