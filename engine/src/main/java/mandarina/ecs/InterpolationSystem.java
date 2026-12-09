package mandarina.ecs;

import mandarina.core.EngineModule;
import mandarina.core.StepContext;
import mandarina.math.Transform;

/**
 * Guarda el estado anterior de cada {@link Transform} antes de que la lógica
 * lo modifique.
 *
 * <p>Se instala a mano y va en la prioridad {@code -1000} para ejecutarse al
 * principio de cada paso fijo. Los sistemas del juego deben tener prioridades
 * mayores (por ejemplo, 0 o 10). El renderer combina
 * {@link PreviousTransform} con el estado actual usando {@code alpha}; ver
 * {@link WorldMatrices#interpolatedMatrix}.
 *
 * <p>Es opt-in: sin este sistema, no se crea {@link PreviousTransform} y el
 * renderer dibuja el estado actual. Solo interpola {@link Transform}; las
 * entidades con {@link MatrixTransform} se dibujan con su matriz actual.
 */
@EngineModule(id = "interpolation", priority = -1000, autoInstall = false)
public final class InterpolationSystem implements EntitySystem {

    @Override
    public void onFixedStep(World world, StepContext step) {
        for (Entity entity : world.query(Transform.class)) {
            Transform current = world.require(entity, Transform.class);
            PreviousTransform previous = world.get(entity, PreviousTransform.class);
            if (previous == null) {
                world.add(entity, new PreviousTransform(current));
            } else {
                previous.set(current);
            }
        }
    }
}
