package demo.systems;

import mandarina.core.EngineModule;
import mandarina.core.StepContext;
import mandarina.ecs.Entity;
import mandarina.ecs.EntitySystem;
import mandarina.ecs.World;
import mandarina.math.Transform;
import mandarina.math.Vec3;

/**
 * Sistema que se añade y se quita en caliente con la tecla R de la demo.
 *
 * <p>No tiene constructor vacío relevante para el registro automático (sí lo
 * tiene, pero se marca {@code autoInstall = false}) porque su gracia es
 * instalarlo desde {@code DemoControls} mientras el motor corre.
 */
@EngineModule(id = "spin", priority = 20, autoInstall = false)
public final class SpinSystem implements EntitySystem {

    @Override
    public void onFixedStep(World world, StepContext step) {
        float delta = (float) step.deltaSeconds() * 1.7f;
        for (Entity entity : world.query(Transform.class)) {
            Transform transform = world.require(entity, Transform.class);
            transform.rotation = new Vec3(
                    transform.rotation.x() + delta,
                    transform.rotation.y(),
                    transform.rotation.z() + delta * 0.5f
            );
        }
    }
}
