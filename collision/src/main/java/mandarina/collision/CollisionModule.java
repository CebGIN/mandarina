package mandarina.collision;

import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;
import mandarina.ecs.World;

/**
 * Módulo opcional que crea el {@link CollisionWorld}, lo registra como servicio
 * y lo reconstruye al arrancar.
 *
 * <p>Si el consumidor prefiere construir el mundo a mano, puede registrar
 * {@link CollisionWorld} él mismo y no instalar este módulo. No se deben hacer
 * las dos cosas: el registro de servicios rechaza duplicados.
 *
 * <p>Después de cargar o cambiar un nivel, el consumidor llama a
 * {@link CollisionWorld#rebuild()} o a {@link CollisionWorld#upsert}.
 */
@EngineModule(id = "collision", priority = 5, autoInstall = false)
public final class CollisionModule implements FreeStep {

    private CollisionWorld collision;

    @Override
    public void onStart(EngineServices services) {
        World world = services.require(World.class, "collision");
        collision = new CollisionWorld(world);
        services.register(CollisionWorld.class, collision);
        collision.rebuild();
    }

    @Override
    public void onFrame(FrameContext frame) {
        // La colisión es estática hasta que el consumidor llame a rebuild/upsert.
    }

    public CollisionWorld collision() {
        return collision;
    }
}
