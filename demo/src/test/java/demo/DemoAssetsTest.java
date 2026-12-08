package demo;

import mandarina.render.AssetException;
import mandarina.render.Assets;
import mandarina.render.MeshData;
import mandarina.render.TextureData;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DemoAssetsTest {

    @Test
    void loadsTheTexturedCrateFromTheClasspath() {
        Assets assets = new Assets();

        MeshData mesh = assets.mesh("assets/models/crate.obj");
        TextureData texture = assets.texture("assets/textures/checker.png");

        assertEquals(24, mesh.vertexCount());
        assertEquals(36, mesh.indexCount());
        assertTrue(mesh.hasTexCoords());
        assertEquals(64, texture.width());
        assertEquals(64, texture.height());
    }

    @Test
    void cachesMeshesTexturesAndModels() {
        Assets assets = new Assets();

        MeshData first = assets.mesh("assets/models/crate.obj");
        MeshData second = assets.mesh("assets/models/crate.obj");
        assertSame(first, second);

        var model = assets.model("assets/models/crate.obj", "assets/textures/checker.png");
        var sameModel = assets.model("assets/models/crate.obj", "assets/textures/checker.png");
        assertSame(model, sameModel);
        assertTrue(model.textured());
    }

    @Test
    void missingAssetsFailWithAUsefulMessage() {
        Assets assets = new Assets();

        AssetException error = assertThrows(AssetException.class,
                () -> assets.mesh("assets/models/does-not-exist.obj"));

        assertTrue(error.getMessage().contains("does-not-exist.obj"));
        assertTrue(error.getMessage().contains("classpath"));
    }
}
