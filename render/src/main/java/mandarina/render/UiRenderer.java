package mandarina.render;

import mandarina.math.Vec4;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.FloatBuffer;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

/**
 * Pasada de dibujo de {@link Ui}.
 *
 * <p>La usa {@link Renderer3D} después de los sprites y antes del overlay de
 * métricas. Compone texto, rectángulos e imágenes en un único buffer dinámico y
 * agrupa las órdenes consecutivas que comparten textura; al cambiar de textura
 * vacía el lote. El texto y los rectángulos usan una textura blanca de 1x1, así
 * que el shader es el mismo para todo.
 *
 * <p>Es una clase interna del renderer: no es un módulo del bucle.
 */
final class UiRenderer implements AutoCloseable {

    private static final int FLOATS_PER_VERTEX = 8;
    private static final int VERTICES_PER_QUAD = 6;
    private static final int INITIAL_QUADS = 256;

    private static final String VERTEX_SHADER = """
            #version 330 core
            layout(location = 0) in vec2 aPosition;
            layout(location = 1) in vec2 aTexCoord;
            layout(location = 2) in vec4 aColor;

            uniform vec2 uResolution;

            out vec2 vTexCoord;
            out vec4 vColor;

            void main() {
                vec2 clip = vec2(
                    aPosition.x / uResolution.x * 2.0 - 1.0,
                    1.0 - aPosition.y / uResolution.y * 2.0
                );
                gl_Position = vec4(clip, 0.0, 1.0);
                vTexCoord = aTexCoord;
                vColor = aColor;
            }
            """;

    private static final String FRAGMENT_SHADER = """
            #version 330 core
            in vec2 vTexCoord;
            in vec4 vColor;

            uniform sampler2D uTexture;

            out vec4 fragColor;

            void main() {
                vec4 texel = texture(uTexture, vTexCoord);
                if (texel.a < 0.004) {
                    discard;
                }
                fragColor = texel * vColor;
            }
            """;

    private final Function<TextureData, Texture> textureResolver;
    private final ShaderProgram shader;
    private final int vao;
    private final int vbo;

    private float[] vertices = new float[INITIAL_QUADS * VERTICES_PER_QUAD * FLOATS_PER_VERTEX];
    private int vertexCount;
    private FloatBuffer uploadBuffer = BufferUtils.createFloatBuffer(vertices.length);
    private Texture batchTexture;
    private int width;
    private int height;

    UiRenderer(Function<TextureData, Texture> textureResolver) {
        this.textureResolver = Objects.requireNonNull(textureResolver, "textureResolver");
        this.shader = new ShaderProgram(VERTEX_SHADER, FRAGMENT_SHADER);

        vao = GL30.glGenVertexArrays();
        vbo = GL15.glGenBuffers();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER,
                (long) vertices.length * Float.BYTES, GL15.GL_DYNAMIC_DRAW);

        int stride = FLOATS_PER_VERTEX * Float.BYTES;
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, stride, 0L);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 2, GL11.GL_FLOAT, false, stride, 2L * Float.BYTES);
        GL20.glEnableVertexAttribArray(2);
        GL20.glVertexAttribPointer(2, 4, GL11.GL_FLOAT, false, stride, 4L * Float.BYTES);

        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    /**
     * Dibuja todas las órdenes en orden de capa y de inserción.
     *
     * @param ui     órdenes acumuladas en el frame
     * @param width  ancho del framebuffer
     * @param height alto del framebuffer
     */
    void draw(Ui ui, int width, int height) {
        if (ui.isEmpty() || width <= 0 || height <= 0) {
            return;
        }
        this.width = width;
        this.height = height;
        this.vertexCount = 0;
        this.batchTexture = null;

        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        shader.use();
        shader.set2f("uResolution", width, height);
        shader.set("uTexture", 0);

        for (UiLayer layer : UiLayer.values()) {
            for (Ui.Command command : ui.commands(layer)) {
                switch (command) {
                    case Ui.Text text -> drawText(text);
                    case Ui.Rect rect -> drawRect(rect);
                    case Ui.Image image -> drawImage(image);
                }
            }
        }
        flush();

        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
    }

    private void drawText(Ui.Text text) {
        String content = text.text().toUpperCase(Locale.ROOT);
        float scale = text.scale();
        float textWidth = BitmapFont.textWidth(content, scale);
        float textHeight = BitmapFont.textHeight(scale);
        float x = AnchorMath.originX(text.anchor(), width, textWidth, text.offsetX());
        float y = AnchorMath.originY(text.anchor(), height, textHeight, text.offsetY());

        use(whiteTexture());
        Vec4 color = text.color();
        float cursor = x;
        for (char raw : content.toCharArray()) {
            if (raw < 128) {
                int[] glyph = BitmapFont.glyph(raw);
                if (glyph != null) {
                    for (int row = 0; row < BitmapFont.GLYPH_HEIGHT; row++) {
                        int bits = glyph[row];
                        for (int col = 0; col < BitmapFont.GLYPH_WIDTH; col++) {
                            if ((bits & (1 << (BitmapFont.GLYPH_WIDTH - 1 - col))) != 0) {
                                addQuad(cursor + col * scale, y + row * scale, scale, scale,
                                        color, 0.5f, 0.5f, 0.5f, 0.5f);
                            }
                        }
                    }
                }
            }
            cursor += BitmapFont.advance(scale);
        }
    }

    private void drawRect(Ui.Rect rect) {
        float x = AnchorMath.originX(rect.anchor(), width, rect.width(), rect.offsetX());
        float y = AnchorMath.originY(rect.anchor(), height, rect.height(), rect.offsetY());
        use(whiteTexture());
        addQuad(x, y, rect.width(), rect.height(), rect.color(),
                0.5f, 0.5f, 0.5f, 0.5f);
    }

    private void drawImage(Ui.Image image) {
        float x = AnchorMath.originX(image.anchor(), width, image.width(), image.offsetX());
        float y = AnchorMath.originY(image.anchor(), height, image.height(), image.offsetY());
        use(textureResolver.apply(image.texture()));
        addQuad(x, y, image.width(), image.height(), image.tint(),
                0f, 1f, 1f, 0f);
    }

    private Texture whiteTexture() {
        return textureResolver.apply(null);
    }

    private void use(Texture texture) {
        if (texture == batchTexture) {
            return;
        }
        flush();
        batchTexture = texture;
    }

    private void addQuad(float x, float y, float quadWidth, float quadHeight, Vec4 color,
                         float u0, float v0, float u1, float v1) {
        ensureCapacity(VERTICES_PER_QUAD);
        float x1 = x + quadWidth;
        float y1 = y + quadHeight;
        vertex(x, y, u0, v0, color);
        vertex(x1, y, u1, v0, color);
        vertex(x1, y1, u1, v1, color);
        vertex(x, y, u0, v0, color);
        vertex(x1, y1, u1, v1, color);
        vertex(x, y1, u0, v1, color);
    }

    private void vertex(float x, float y, float u, float v, Vec4 color) {
        int index = vertexCount * FLOATS_PER_VERTEX;
        vertices[index] = x;
        vertices[index + 1] = y;
        vertices[index + 2] = u;
        vertices[index + 3] = v;
        vertices[index + 4] = color.x();
        vertices[index + 5] = color.y();
        vertices[index + 6] = color.z();
        vertices[index + 7] = color.w();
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

    private void flush() {
        if (vertexCount == 0 || batchTexture == null) {
            return;
        }
        int floats = vertexCount * FLOATS_PER_VERTEX;
        if (uploadBuffer.capacity() < floats) {
            uploadBuffer = BufferUtils.createFloatBuffer(floats);
        }
        uploadBuffer.clear();
        uploadBuffer.put(vertices, 0, floats);
        uploadBuffer.flip();

        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, uploadBuffer, GL15.GL_DYNAMIC_DRAW);
        batchTexture.bind(0);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, vertexCount);
        GL30.glBindVertexArray(0);
        vertexCount = 0;
    }

    @Override
    public void close() {
        GL15.glDeleteBuffers(vbo);
        GL30.glDeleteVertexArrays(vao);
        shader.close();
    }
}
