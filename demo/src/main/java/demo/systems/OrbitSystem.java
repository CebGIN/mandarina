package demo.systems;

import mandarina.core.EngineModule;
import mandarina.core.StepContext;
import mandarina.ecs.Entity;
import mandarina.ecs.EntitySystem;
import mandarina.ecs.World;
import mandarina.math.Transform;
import mandarina.math.Vec3;

/**
 * Mueve los cubos que tienen {@link Orbit}. Se instala automáticamente porque
 * tiene constructor vacío y {@code autoInstall = true}.
 */
@EngineModule(id = "orbit", priority = 10, autoInstall = true)
public final class OrbitSystem implements EntitySystem {

    private double elapsed;

    @Override
    public void onFixedStep(World world, StepContext step) {
        elapsed += step.deltaSeconds();
        for (Entity entity : world.query(Transform.class, Orbit.class)) {
            Transform transform = world.require(entity, Transform.class);
            Orbit orbit = world.require(entity, Orbit.class);

            double angle = orbit.phase() + elapsed * orbit.speed();
            transform.position = new Vec3(
                    (float) (Math.cos(angle) * orbit.radius()),
                    orbit.height() + (float) Math.sin(angle * 2.0) * 0.35f,
                    (float) (Math.sin(angle) * orbit.radius())
            );
            // No se toca X/Z: así el sistema de giro en caliente puede sumar
            // inclinación sin que este la borre cada paso.
            transform.rotation = new Vec3(
                    transform.rotation.x(),
                    (float) angle,
                    transform.rotation.z()
            );
        }
    }
}
