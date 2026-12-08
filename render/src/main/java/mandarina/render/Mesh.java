package mandarina.render;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/** Malla estática: un cubo con posiciones y normales. */
public final class Mesh implements AutoCloseable {

    private final int vao;
    private final int vbo;
    private final int ebo;
    private final int indexCount;

    private Mesh(int vao, int vbo, int ebo, int indexCount) {
        this.vao = vao;
        this.vbo = vbo;
        this.ebo = ebo;
        this.indexCount = indexCount;
    }

    public static Mesh cube() {
        float[] vertices = {
                // frente (+z)
                -0.5f, -0.5f, 0.5f, 0, 0, 1,
                 0.5f, -0.5f, 0.5f, 0, 0, 1,
                 0.5f,  0.5f, 0.5f, 0, 0, 1,
                -0.5f,  0.5f, 0.5f, 0, 0, 1,
                // atrás (-z)
                 0.5f, -0.5f, -0.5f, 0, 0, -1,
                -0.5f, -0.5f, -0.5f, 0, 0, -1,
                -0.5f,  0.5f, -0.5f, 0, 0, -1,
                 0.5f,  0.5f, -0.5f, 0, 0, -1,
                // izquierda (-x)
                -0.5f, -0.5f, -0.5f, -1, 0, 0,
                -0.5f, -0.5f,  0.5f, -1, 0, 0,
                -0.5f,  0.5f,  0.5f, -1, 0, 0,
                -0.5f,  0.5f, -0.5f, -1, 0, 0,
                // derecha (+x)
                 0.5f, -0.5f,  0.5f, 1, 0, 0,
                 0.5f, -0.5f, -0.5f, 1, 0, 0,
                 0.5f,  0.5f, -0.5f, 1, 0, 0,
                 0.5f,  0.5f,  0.5f, 1, 0, 0,
                // arriba (+y)
                -0.5f, 0.5f,  0.5f, 0, 1, 0,
                 0.5f, 0.5f,  0.5f, 0, 1, 0,
                 0.5f, 0.5f, -0.5f, 0, 1, 0,
                -0.5f, 0.5f, -0.5f, 0, 1, 0,
                // abajo (-y)
                -0.5f, -0.5f, -0.5f, 0, -1, 0,
                 0.5f, -0.5f, -0.5f, 0, -1, 0,
                 0.5f, -0.5f,  0.5f, 0, -1, 0,
                -0.5f, -0.5f,  0.5f, 0, -1, 0
        };
        int[] indices = new int[36];
        for (int face = 0; face < 6; face++) {
            int base = face * 4;
            int offset = face * 6;
            indices[offset] = base;
            indices[offset + 1] = base + 1;
            indices[offset + 2] = base + 2;
            indices[offset + 3] = base;
            indices[offset + 4] = base + 2;
            indices[offset + 5] = base + 3;
        }

        int vao = GL30.glGenVertexArrays();
        int vbo = GL15.glGenBuffers();
        int ebo = GL15.glGenBuffers();

        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ebo);

        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer vertexBuffer = stack.mallocFloat(vertices.length);
            vertexBuffer.put(vertices).flip();
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, vertexBuffer, GL15.GL_STATIC_DRAW);

            IntBuffer indexBuffer = stack.mallocInt(indices.length);
            indexBuffer.put(indices).flip();
            GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, indexBuffer, GL15.GL_STATIC_DRAW);
        }

        int stride = 6 * Float.BYTES;
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, stride, 0L);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 3, GL11.GL_FLOAT, false, stride, 3L * Float.BYTES);

        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, 0);

        return new Mesh(vao, vbo, ebo, indices.length);
    }

    public void draw() {
        GL30.glBindVertexArray(vao);
        GL11.glDrawElements(GL11.GL_TRIANGLES, indexCount, GL11.GL_UNSIGNED_INT, 0L);
        GL30.glBindVertexArray(0);
    }

    @Override
    public void close() {
        GL15.glDeleteBuffers(vbo);
        GL15.glDeleteBuffers(ebo);
        GL30.glDeleteVertexArrays(vao);
    }
}
