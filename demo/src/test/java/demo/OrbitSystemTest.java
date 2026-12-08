package demo;

import demo.systems.Orbit;
import demo.systems.OrbitSystem;
import mandarina.core.Engine;
import mandarina.core.EngineConfig;
import mandarina.ecs.Entity;
import mandarina.ecs.World;
import mandarina.math.Transform;
import mandarina.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotEquals;

class OrbitSystemTest {

    @Test
    void orbitMovesEntitiesAtFixedStep() {
        Engine engine = new Engine(EngineConfig.builder().fixedStep(0.1).build());
        engine.install(new OrbitSystem());
        World world = engine.world();

        Entity entity = world.create();
        Transform transform = new Transform(new Vec3(3, 0, 0));
        world.add(entity, transform);
        world.add(entity, new Orbit(3, 1, 0, 0));

        engine.tick(0.1);

        assertNotEquals(new Vec3(3, 0, 0), transform.position);
        engine.stop();
    }
}
