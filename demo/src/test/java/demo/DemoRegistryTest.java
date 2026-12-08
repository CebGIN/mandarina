package demo;

import demo.registry.MandarinaRegistry;
import mandarina.core.Engine;
import mandarina.core.EngineConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DemoRegistryTest {

    @Test
    void generatedRegistryInstallsTheAutoModules() {
        Engine engine = new Engine(EngineConfig.builder().headless(true).build());

        MandarinaRegistry.install(engine);

        assertTrue(engine.listModules().stream().anyMatch(module -> module.id().equals("orbit")));
        assertEquals(1, engine.listModules().size());
        engine.stop();
    }
}
