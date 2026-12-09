package mandarina.render;

import mandarina.ecs.Entity;
import mandarina.ecs.World;
import mandarina.ecs.WorldMatrices;
import mandarina.math.Mat4;
import mandarina.math.Vec3;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Pasada de dibujo de {@link Sprite}.
 *
 * <p>La usa {@link Renderer3D} después de las mallas opacas y antes del overlay.
 * Mantiene un quad compartido y su propio shader sin iluminación. Los sprites se
 * ordenan por capa y, dentro de la misma capa, de más lejano a más cercano. Se
 * dibujan con mezcla alfa, test de profundidad y sin escritura en el buffer de
 * profundidad.
 *
 * <p>Es una clase interna del renderer: no es un módulo del bucle.
 */
final class SpritePass {

    private static final String VERTEX_SHADER = """
            #version 330 core
            layout(location = 0) in vec3 aPosition;
            layout(location = 2) in vec2 aTexCoord;

            uniform mat4 uModel;
            uniform mat4 uView;
            uniform mat4 uProjection;

            out vec2 vTexCoord;

            void main() {
                vTexCoord = aTexCoord;
                gl_Position = uProjection * uView * uModel * vec4(aPosition, 1.0);
            }
            """;

    private static final String FRAGMENT_SHADER = """
            #version 330 core
            in vec2 vTexCoord;

            uniform sampler2D uTexture;
            uniform vec3 uTint;

            out vec4 fragColor;

            void main() {
                vec4 texel = texture(uTexture, vTexCoord);
                if (texel.a < 0.01) {
                    discard;
                }
                fragColor = vec4(uTint * texel.rgb, texel.a);
            }
            """;

    private final Function<TextureData, Texture> textureResolver;
    private final ShaderProgram shader;
    private final Mesh quad;
    private final List<Draw> draws = new ArrayList<>();

    SpritePass(Function<TextureData, Texture> textureResolver) {
        this.textureResolver = Objects.requireNonNull(textureResolver, "textureResolver");
        this.shader = new ShaderProgram(VERTEX_SHADER, FRAGMENT_SHADER);
        this.quad = new Mesh(MeshData.quad());
    }

    void draw(World world, Camera camera, Mat4 projection, Mat4 view, float alpha) {
        draws.clear();
        Vec3 cameraPosition = camera.position();
        for (Entity entity : world.query(Sprite.class)) {
            Sprite sprite = world.require(entity, Sprite.class);
            Mat4 spatial = WorldMatrices.interpolatedMatrix(world, entity, alpha);
            if (spatial == null) {
                continue;
            }
            Vec3 position = spatial.transformPoint(Vec3.ZERO);
            float distanceSquared = position.sub(cameraPosition).lengthSquared();
            draws.add(new Draw(sprite, spatial, distanceSquared));
        }
        if (draws.isEmpty()) {
            return;
        }

        draws.sort((a, b) -> compareOrder(
                a.sprite.layer(), a.distanceSquared,
                b.sprite.layer(), b.distanceSquared
        ));

        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        shader.use();
        shader.set("uProjection", projection);
        shader.set("uView", view);
        shader.set("uTexture", 0);

        for (Draw draw : draws) {
            Mat4 model = SpriteGeometry.matrixFor(draw.sprite, draw.spatial, camera);
            textureResolver.apply(draw.sprite.texture()).bind(0);
            shader.set("uModel", model);
            shader.set("uTint", draw.sprite.tint());
            quad.draw();
        }

        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
    }

    /**
     * Orden de dibujo: primero la capa menor. Dentro de la misma capa, primero
     * el sprite más lejano para que la mezcla alfa quede bien.
     *
     * @param layerA           capa del primer sprite
     * @param distanceSquaredA distancia al cuadrado del primero
     * @param layerB           capa del segundo sprite
     * @param distanceSquaredB distancia al cuadrado del segundo
     * @return comparación para ordenar de atrás hacia delante
     */
    static int compareOrder(int layerA, float distanceSquaredA, int layerB, float distanceSquaredB) {
        int byLayer = Integer.compare(layerA, layerB);
        if (byLayer != 0) {
            return byLayer;
        }
        return Float.compare(distanceSquaredB, distanceSquaredA);
    }

    void close() {
        quad.close();
        shader.close();
    }

    private record Draw(Sprite sprite, Mat4 spatial, float distanceSquared) {
    }
}
