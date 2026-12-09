package mandarina.render;

import mandarina.core.StepContext;
import mandarina.ecs.Entity;
import mandarina.ecs.World;
import mandarina.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpriteAnimationSystemTest {

    private static final StepContext STEP = new StepContext(0, 0, 1, 0.15, 0);

    @Test
    void replacesTheSpriteTextureWhenTheFrameChanges() {
        TextureData a = TextureData.solid(1, 1, new Vec3(1, 0, 0));
        TextureData b = TextureData.solid(1, 1, new Vec3(0, 1, 0));
        World world = new World();
        Entity entity = world.create();
        world.add(entity, new Sprite(a, 2, 2));
        world.add(entity, new SpriteAnimation(List.of(a, b), 10, true));

        new SpriteAnimationSystem().onFixedStep(world, STEP);

        assertEquals(b, world.require(entity, Sprite.class).texture());
    }

    @Test
    void leavesEntitiesWithoutAnimationUntouched() {
        TextureData a = TextureData.solid(1, 1, Vec3.ONE);
        World world = new World();
        Entity entity = world.create();
        world.add(entity, new Sprite(a, 2, 2));

        new SpriteAnimationSystem().onFixedStep(world, STEP);

        assertEquals(a, world.require(entity, Sprite.class).texture());
    }
}
