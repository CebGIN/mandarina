package mandarina.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandLineTest {

    @Test
    void parsesAllFlags() {
        CommandLine.Options options = CommandLine.parse(new String[]{
                "--frames", "120",
                "--hz", "60",
                "--fixed-dt", "0.02",
                "--max-steps", "4",
                "--time-scale", "2",
                "--window", "800x600",
                "--pause",
                "--headless",
                "--no-vsync",
                "--no-metrics",
                "--disable", "render",
                "--priority", "physics=7"
        }, EngineConfig.defaults());

        EngineConfig config = options.config();
        assertEquals(120, config.frameLimit());
        assertEquals(60, config.targetHz());
        assertEquals(0.02, config.fixedStepSeconds(), 1e-9);
        assertEquals(4, config.maxCatchUpSteps());
        assertEquals(2.0, config.initialTimeScale(), 1e-9);
        assertEquals(800, config.windowWidth());
        assertEquals(600, config.windowHeight());
        assertTrue(config.startPaused());
        assertTrue(config.headless());
        assertFalse(config.vsync());
        assertFalse(config.metricsEnabled());
        assertFalse(config.settingsFor("render").orElseThrow().enabled());
        assertEquals(7, config.settingsFor("physics").orElseThrow().priority());
    }

    @Test
    void acceptsEqualsForm() {
        EngineConfig config = CommandLine.parse(new String[]{
                "--frames=30", "--window=640x480", "--disable=audio"
        }, EngineConfig.defaults()).config();

        assertEquals(30, config.frameLimit());
        assertEquals(640, config.windowWidth());
        assertFalse(config.settingsFor("audio").orElseThrow().enabled());
    }

    @Test
    void helpAndListAreSwitches() {
        assertTrue(CommandLine.parse(new String[]{"--help"}, EngineConfig.defaults()).help());
        assertTrue(CommandLine.parse(new String[]{"-h"}, EngineConfig.defaults()).help());
        assertTrue(CommandLine.parse(new String[]{"--list"}, EngineConfig.defaults()).list());
        assertThrows(ConfigurationException.class,
                () -> CommandLine.parse(new String[]{"--help=yes"}, EngineConfig.defaults()));
    }

    @Test
    void rejectsUnknownFlagsAndBadValues() {
        assertThrows(ConfigurationException.class,
                () -> CommandLine.parse(new String[]{"--wat"}, EngineConfig.defaults()));
        assertThrows(ConfigurationException.class,
                () -> CommandLine.parse(new String[]{"--frames"}, EngineConfig.defaults()));
        assertThrows(ConfigurationException.class,
                () -> CommandLine.parse(new String[]{"--frames", "abc"}, EngineConfig.defaults()));
        assertThrows(ConfigurationException.class,
                () -> CommandLine.parse(new String[]{"--window", "800"}, EngineConfig.defaults()));
        assertThrows(ConfigurationException.class,
                () -> CommandLine.parse(new String[]{"--priority", "render"}, EngineConfig.defaults()));
        assertThrows(ConfigurationException.class,
                () -> CommandLine.parse(new String[]{"sobra"}, EngineConfig.defaults()));
        assertThrows(ConfigurationException.class,
                () -> CommandLine.parse(new String[]{"--max-steps", "0"}, EngineConfig.defaults()));
        assertThrows(ConfigurationException.class,
                () -> CommandLine.parse(new String[]{"--fixed-dt", "0"}, EngineConfig.defaults()));
    }

    @Test
    void enableOverridesAPreviousDisable() {
        EngineConfig config = CommandLine.parse(new String[]{
                "--disable", "render", "--enable", "render"
        }, EngineConfig.defaults()).config();

        assertTrue(config.settingsFor("render").orElseThrow().enabled());
    }
}
