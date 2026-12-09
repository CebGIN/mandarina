package mandarina.collision;

import mandarina.core.Engine;
import mandarina.core.EngineConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class CollisionModuleTest {

    @Test
    void moduleRegistersTheCollisionWorld() {
        Engine engine = new Engine(EngineConfig.defaults());
        engine.install(new CollisionModule());

        engine.start();
        CollisionWorld collision = engine.services().require(CollisionWorld.class, "test");

        assertNotNull(collision);
        engine.stop();
    }
}
