package mandarina.render;

import mandarina.core.Engine;
import mandarina.core.EngineConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiModuleTest {

    @Test
    void registersAndClearsUiEachFrame() {
        Engine engine = new Engine(EngineConfig.builder().metrics(false).build());
        engine.install(new UiModule());
        engine.start();
        try {
            Ui ui = engine.services().require(Ui.class);
            ui.text("hola", 0, 0, 1, new mandarina.math.Vec4(1, 1, 1, 1));
            assertFalse(ui.isEmpty());

            engine.tick(1.0 / 60.0);

            assertTrue(ui.isEmpty());
        } finally {
            engine.stop();
        }
    }
}
