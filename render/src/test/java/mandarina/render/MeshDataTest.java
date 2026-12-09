package mandarina.render;

import mandarina.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MeshDataTest {

    @Test
    void quadIsCenteredAndHasUVs() {
        MeshData quad = MeshData.quad();

        assertEquals(4, quad.vertexCount());
        assertEquals(6, quad.indexCount());
        assertTrue(quad.hasTexCoords());
        assertEquals(new Vec3(-0.5f, -0.5f, 0), quad.boundsMin());
        assertEquals(new Vec3(0.5f, 0.5f, 0), quad.boundsMax());
    }
}
