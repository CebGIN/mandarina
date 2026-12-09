package mandarina.render;

import mandarina.math.Vec3;

import java.util.Arrays;
import java.util.Objects;

/**
 * Geometría de una malla en CPU, sin ningún recurso de OpenGL.
 *
 * <p>Los vértices están intercalados con el layout que usa el renderer:
 * {@code posición(3) + normal(3) + UV(2)}. Los índices son triángulos con
 * enteros de 32 bits. Separar estos datos de {@link Mesh} permite cargar y
 * probar modelos sin contexto gráfico y subirlos a GPU una sola vez.
 *
 * <p>Un {@code MeshData} es inmutable desde fuera: las arrays se copian al
 * construirlo y las accessors devuelven copias.
 */
public final class MeshData {

    /** Cantidad de floats por vértice: posición, normal y UV. */
    public static final int VERTEX_FLOATS = 8;
    /** Componentes de posición. */
    public static final int POSITION_COMPONENTS = 3;
    /** Componentes de normal. */
    public static final int NORMAL_COMPONENTS = 3;
    /** Componentes de coordenada de textura. */
    public static final int UV_COMPONENTS = 2;

    private final float[] vertices;
    private final int[] indices;
    private final boolean hasTexCoords;
    private final Vec3 boundsMin;
    private final Vec3 boundsMax;

    public MeshData(float[] vertices, int[] indices) {
        this(vertices, indices, false);
    }

    /**
     * @param vertices    datos intercalados pos3 + normal3 + uv2
     * @param indices     índices de triángulos
     * @param hasTexCoords si las UV son reales o solo relleno
     */
    public MeshData(float[] vertices, int[] indices, boolean hasTexCoords) {
        Objects.requireNonNull(vertices, "vertices");
        Objects.requireNonNull(indices, "indices");
        if (vertices.length == 0 || vertices.length % VERTEX_FLOATS != 0) {
            throw new IllegalArgumentException("Los vértices deben ser un múltiplo no vacío de "
                    + VERTEX_FLOATS + " floats, recibido " + vertices.length);
        }
        if (indices.length == 0 || indices.length % 3 != 0) {
            throw new IllegalArgumentException("Los índices deben ser triángulos (múltiplo de 3), recibido "
                    + indices.length);
        }

        int vertexCount = vertices.length / VERTEX_FLOATS;
        for (int index : indices) {
            if (index < 0 || index >= vertexCount) {
                throw new IllegalArgumentException("Índice de vértice fuera de rango: " + index
                        + " (hay " + vertexCount + ")");
            }
        }
        for (float value : vertices) {
            if (!Float.isFinite(value)) {
                throw new IllegalArgumentException("La malla contiene un valor no finito: " + value);
            }
        }

        this.vertices = Arrays.copyOf(vertices, vertices.length);
        this.indices = Arrays.copyOf(indices, indices.length);
        this.hasTexCoords = hasTexCoords;

        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        float maxZ = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < vertices.length; i += VERTEX_FLOATS) {
            float x = vertices[i];
            float y = vertices[i + 1];
            float z = vertices[i + 2];
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            minZ = Math.min(minZ, z);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
            maxZ = Math.max(maxZ, z);
        }
        this.boundsMin = new Vec3(minX, minY, minZ);
        this.boundsMax = new Vec3(maxX, maxY, maxZ);
    }

    /** @return una copia de los vértices intercalados */
    public float[] vertices() {
        return Arrays.copyOf(vertices, vertices.length);
    }

    /** @return una copia de los índices */
    public int[] indices() {
        return Arrays.copyOf(indices, indices.length);
    }

    public int vertexCount() {
        return vertices.length / VERTEX_FLOATS;
    }

    public int indexCount() {
        return indices.length;
    }

    public int triangleCount() {
        return indices.length / 3;
    }

    public boolean hasTexCoords() {
        return hasTexCoords;
    }

    public Vec3 boundsMin() {
        return boundsMin;
    }

    public Vec3 boundsMax() {
        return boundsMax;
    }

    /** Quad unitario en el plano XY, centrado y con UV completas. */
    public static MeshData quad() {
        float[] vertices = {
                -0.5f, -0.5f, 0f, 0f, 0f, 1f, 0f, 0f,
                0.5f, -0.5f, 0f, 0f, 0f, 1f, 1f, 0f,
                0.5f, 0.5f, 0f, 0f, 0f, 1f, 1f, 1f,
                -0.5f, 0.5f, 0f, 0f, 0f, 1f, 0f, 1f
        };
        int[] indices = {0, 1, 2, 0, 2, 3};
        return new MeshData(vertices, indices, true);
    }

    /** Cubo unitario con UV por cara, apto para texturizar. */
    public static MeshData cube() {        float[] vertices = new float[24 * VERTEX_FLOATS];
        int cursor = 0;

        // frente (+z)
        cursor = quad(vertices, cursor, -0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f,
                0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0, 0, 1);
        // atrás (-z)
        cursor = quad(vertices, cursor, 0.5f, -0.5f, -0.5f, -0.5f, -0.5f, -0.5f,
                -0.5f, 0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0, 0, -1);
        // izquierda (-x)
        cursor = quad(vertices, cursor, -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, 0.5f,
                -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, -0.5f, -1, 0, 0);
        // derecha (+x)
        cursor = quad(vertices, cursor, 0.5f, -0.5f, 0.5f, 0.5f, -0.5f, -0.5f,
                0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 1, 0, 0);
        // arriba (+y)
        cursor = quad(vertices, cursor, -0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f,
                0.5f, 0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0, 1, 0);
        // abajo (-y)
        quad(vertices, cursor, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, -0.5f,
                0.5f, -0.5f, 0.5f, -0.5f, -0.5f, 0.5f, 0, -1, 0);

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
        return new MeshData(vertices, indices, true);
    }

    private static int quad(float[] out, int cursor,
                            float x0, float y0, float z0,
                            float x1, float y1, float z1,
                            float x2, float y2, float z2,
                            float x3, float y3, float z3,
                            float nx, float ny, float nz) {
        cursor = vertex(out, cursor, x0, y0, z0, nx, ny, nz, 0, 0);
        cursor = vertex(out, cursor, x1, y1, z1, nx, ny, nz, 1, 0);
        cursor = vertex(out, cursor, x2, y2, z2, nx, ny, nz, 1, 1);
        return vertex(out, cursor, x3, y3, z3, nx, ny, nz, 0, 1);
    }

    private static int vertex(float[] out, int cursor,
                              float x, float y, float z,
                              float nx, float ny, float nz,
                              float u, float v) {
        out[cursor++] = x;
        out[cursor++] = y;
        out[cursor++] = z;
        out[cursor++] = nx;
        out[cursor++] = ny;
        out[cursor++] = nz;
        out[cursor++] = u;
        out[cursor++] = v;
        return cursor;
    }
}
