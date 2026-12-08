package mandarina.render;

import mandarina.math.Vec3;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ObjLoaderTest {

    private static final float EPS = 1e-5f;

    @Test
    void loadsATriangleAndComputesItsNormal() {
        MeshData mesh = ObjLoader.loadText("""
                v 0 0 0
                v 1 0 0
                v 0 1 0
                f 1 2 3
                """);

        assertEquals(3, mesh.vertexCount());
        assertEquals(3, mesh.indexCount());
        assertEquals(1, mesh.triangleCount());
        assertFalse(mesh.hasTexCoords());
        assertEquals(new Vec3(0, 0, 0), mesh.boundsMin());
        assertEquals(new Vec3(1, 1, 0), mesh.boundsMax());
        assertNormal(mesh, 0, 0, 0, 1);
    }

    @Test
    void triangulatesQuadsAndKeepsUvsAndNormals() {
        MeshData mesh = ObjLoader.loadText("""
                v 0 0 0
                v 1 0 0
                v 1 1 0
                v 0 1 0
                vt 0 0
                vt 1 0
                vt 1 1
                vt 0 1
                vn 0 0 1
                f 1/1/1 2/2/1 3/3/1 4/4/1
                """);

        assertEquals(4, mesh.vertexCount());
        assertEquals(6, mesh.indexCount());
        assertEquals(2, mesh.triangleCount());
        assertTrue(mesh.hasTexCoords());
        assertEquals(0, uv(mesh, 0, 0), EPS);
        assertEquals(1, uv(mesh, 1, 2), EPS);
    }

    @Test
    void resolvesNegativeIndices() {
        MeshData mesh = ObjLoader.loadText("""
                v 0 0 0
                v 1 0 0
                v 0 1 0
                f -3 -2 -1
                """);

        assertEquals(3, mesh.vertexCount());
        assertEquals(3, mesh.indexCount());
    }

    @Test
    void deduplicatesSharedVertices() {
        MeshData mesh = ObjLoader.loadText("""
                v 0 0 0
                v 1 0 0
                v 0 1 0
                v 1 1 0
                f 1 2 3
                f 2 4 3
                """);

        assertEquals(4, mesh.vertexCount());
        assertEquals(6, mesh.indexCount());
    }

    @Test
    void acceptsInputStreamsAndComments() {
        String source = """
                # comentario
                v 0 0 0
                v 1 0 0
                v 0 1 0
                f 1 2 3 # cara
                """;
        MeshData mesh = ObjLoader.load(new ByteArrayInputStream(source.getBytes(StandardCharsets.UTF_8)));

        assertEquals(3, mesh.vertexCount());
    }

    @Test
    void rejectsOutOfRangeIndicesWithTheLineNumber() {
        AssetException error = assertThrows(AssetException.class, () -> ObjLoader.loadText("""
                v 0 0 0
                v 1 0 0
                v 0 1 0
                f 1 2 9
                """));

        assertTrue(error.getMessage().contains("Línea 4"));
        assertTrue(error.getMessage().contains("fuera de rango"));
    }

    @Test
    void rejectsFacesWithLessThanThreeVertices() {
        assertThrows(AssetException.class, () -> ObjLoader.loadText("""
                v 0 0 0
                v 1 0 0
                f 1 2
                """));
    }

    @Test
    void rejectsEmptyObjects() {
        assertThrows(AssetException.class, () -> ObjLoader.loadText("# solo un comentario"));
        assertThrows(AssetException.class, () -> ObjLoader.loadText("v 0 0 0"));
    }

    @Test
    void unitCubeHasUVsAndThirtySixIndices() {
        MeshData cube = MeshData.cube();

        assertEquals(24, cube.vertexCount());
        assertEquals(36, cube.indexCount());
        assertEquals(12, cube.triangleCount());
        assertTrue(cube.hasTexCoords());
        assertEquals(new Vec3(-0.5f, -0.5f, -0.5f), cube.boundsMin());
        assertEquals(new Vec3(0.5f, 0.5f, 0.5f), cube.boundsMax());
    }

    private static void assertNormal(MeshData mesh, int vertex, float x, float y, float z) {
        float[] data = mesh.vertices();
        int base = vertex * MeshData.VERTEX_FLOATS + 3;
        assertEquals(x, data[base], EPS);
        assertEquals(y, data[base + 1], EPS);
        assertEquals(z, data[base + 2], EPS);
    }

    private static float uv(MeshData mesh, int vertex, int component) {
        return mesh.vertices()[vertex * MeshData.VERTEX_FLOATS + 6 + component];
    }
}
