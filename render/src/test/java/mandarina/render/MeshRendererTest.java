package mandarina.render;

import mandarina.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MeshRendererTest {

    @Test
    void colorConstructorUsesTheSharedCube() {
        MeshRenderer renderer = new MeshRenderer(new Vec3(0.2f, 0.4f, 1f));

        assertEquals(Model.CUBE, renderer.model());
        assertEquals(new Vec3(0.2f, 0.4f, 1f), renderer.tint());
    }

    @Test
    void rejectsTintsOutsideTheUnitRange() {
        assertThrows(IllegalArgumentException.class,
                () -> new MeshRenderer(Model.CUBE, new Vec3(1.2f, 0, 0)));
    }

    @Test
    void texturedModelKeepsItsTexture() {
        TextureData texture = TextureData.solid(1, 1, Vec3.ONE);
        Model model = new Model(MeshData.cube(), texture);
        MeshRenderer renderer = new MeshRenderer(model, Vec3.ONE);

        assertEquals(texture, renderer.model().texture());
    }
}
