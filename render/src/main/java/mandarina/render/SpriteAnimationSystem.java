package mandarina.render;

import mandarina.core.EngineModule;
import mandarina.core.StepContext;
import mandarina.ecs.Entity;
import mandarina.ecs.EntitySystem;
import mandarina.ecs.World;

/**
 * Avanza las {@link SpriteAnimation} y actualiza la textura del {@link Sprite}.
 *
 * <p>Es un sistema de paso fijo opt-in: se instala a mano. Va en la prioridad
 * 30, después de la lógica habitual de movimiento. Si el fotograma no cambia,
 * no reemplaza el componente.
 */
@EngineModule(id = "sprite-animation", priority = 30, autoInstall = false)
public final class SpriteAnimationSystem implements EntitySystem {

    @Override
    public void onFixedStep(World world, StepContext step) {
        for (Entity entity : world.query(Sprite.class, SpriteAnimation.class)) {
            Sprite sprite = world.require(entity, Sprite.class);
            SpriteAnimation animation = world.require(entity, SpriteAnimation.class);

            animation.advance(step.deltaSeconds());
            TextureData frame = animation.currentFrame();
            if (sprite.texture() != frame) {
                world.add(entity, sprite.withTexture(frame));
            }
        }
    }
}
