package mandarina.core;

import java.util.Locale;

/**
 * Parser de la línea de comandos del motor.
 *
 * <p>Todos los flags son del motor: no hay flags "que pertenecen a un módulo"
 * ni parámetros desconocidos que se ignoren. Un flag mal escrito es un error
 * de configuración, no un silencio. Los valores por módulo se expresan con su
 * id: {@code --disable metrics}, {@code --priority render=1000}.
 */
public final class CommandLine {

    private CommandLine() {
    }

    /**
     * Resultado del parseo.
     *
     * @param config configuración base con los flags aplicados
     * @param help   el usuario pidió la ayuda
     * @param list   el usuario pidió listar los módulos y salir
     */
    public record Options(EngineConfig config, boolean help, boolean list) {
    }

    /**
     * Aplica los flags sobre una configuración base.
     *
     * @param args argumentos de la línea de comandos
     * @param base configuración base
     * @return configuración resultante y flags de ayuda/listado
     * @throws ConfigurationException si un flag es desconocido o un valor no es válido
     */
    public static Options parse(String[] args, EngineConfig base) {
        EngineConfig.Builder builder = base.toBuilder();
        boolean help = false;
        boolean list = false;

        for (int i = 0; i < args.length; i++) {
            String raw = args[i];
            if (!raw.startsWith("-")) {
                throw new ConfigurationException("Argumento inesperado: '" + raw + "'. Usa --help para ver las opciones.");
            }

            String name = raw;
            String inline = null;
            int equals = raw.indexOf('=');
            if (equals > 0) {
                name = raw.substring(0, equals);
                inline = raw.substring(equals + 1);
            }

            switch (name) {
                case "-h", "--help" -> {
                    requireSwitchWithoutValue(name, inline);
                    help = true;
                }
                case "--list" -> {
                    requireSwitchWithoutValue(name, inline);
                    list = true;
                }
                case "--disable" -> {
                    Value value = value(args, i, name, inline);
                    builder.disable(value.text());
                    i = value.index();
                }
                case "--enable" -> {
                    Value value = value(args, i, name, inline);
                    builder.enable(value.text());
                    i = value.index();
                }
                case "--priority" -> {
                    Value value = value(args, i, name, inline);
                    int split = value.text().lastIndexOf('=');
                    if (split <= 0 || split == value.text().length() - 1) {
                        throw new ConfigurationException("--priority espera id=numero, recibido '" + value.text() + "'");
                    }
                    String id = value.text().substring(0, split);
                    int priority = parseInt(name, value.text().substring(split + 1));
                    builder.priority(id, priority);
                    i = value.index();
                }
                case "--fixed-dt" -> {
                    Value value = value(args, i, name, inline);
                    builder.fixedStep(parseDouble(name, value.text()));
                    i = value.index();
                }
                case "--max-steps" -> {
                    Value value = value(args, i, name, inline);
                    builder.maxCatchUpSteps(parseInt(name, value.text()));
                    i = value.index();
                }
                case "--time-scale" -> {
                    Value value = value(args, i, name, inline);
                    builder.timeScale(parseDouble(name, value.text()));
                    i = value.index();
                }
                case "--frames" -> {
                    Value value = value(args, i, name, inline);
                    builder.frameLimit(parseLong(name, value.text()));
                    i = value.index();
                }
                case "--hz", "--target-hz" -> {
                    Value value = value(args, i, name, inline);
                    builder.targetHz(parseDouble(name, value.text()));
                    i = value.index();
                }
                case "--window" -> {
                    Value value = value(args, i, name, inline);
                    String[] parts = value.text().toLowerCase(Locale.ROOT).split("x");
                    if (parts.length != 2) {
                        throw new ConfigurationException("--window espera ANCHOxALTO, recibido '" + value.text() + "'");
                    }
                    builder.window(parseInt(name, parts[0]), parseInt(name, parts[1]));
                    i = value.index();
                }
                case "--pause" -> {
                    requireSwitchWithoutValue(name, inline);
                    builder.startPaused(true);
                }
                case "--headless" -> {
                    requireSwitchWithoutValue(name, inline);
                    builder.headless(true);
                }
                case "--metrics" -> {
                    requireSwitchWithoutValue(name, inline);
                    builder.metrics(true);
                }
                case "--no-metrics" -> {
                    requireSwitchWithoutValue(name, inline);
                    builder.metrics(false);
                }
                case "--vsync" -> {
                    requireSwitchWithoutValue(name, inline);
                    builder.vsync(true);
                }
                case "--no-vsync" -> {
                    requireSwitchWithoutValue(name, inline);
                    builder.vsync(false);
                }
                default -> throw new ConfigurationException("Flag desconocido: '" + name
                        + "'. Usa --help para ver las opciones.");
            }
        }

        return new Options(builder.build(), help, list);
    }

    /** Texto de ayuda en español, pensado para consola.
     *
     * @return el texto completo de ayuda
     */
    public static String help() {
        return """
                Mandarina — motor 3D mínimo con bucle de módulos

                Uso:
                  demo [opciones]

                Opciones del motor:
                  --help, -h            Muestra esta ayuda
                  --list                Lista los módulos instalados y sale
                  --frames N            Ejecuta N frames y termina (-1 = sin límite)
                  --hz R                Ritmo objetivo en Hz (0 = sin límite propio)
                  --fixed-dt S          Tamaño del paso de simulación, en segundos
                  --max-steps N         Máximo de pasos de simulación por frame
                  --time-scale X        Escala de tiempo inicial (1.0 = normal)
                  --pause               Arranca con la simulación en pausa
                  --headless            No instala ventana ni render (demo)
                  --window ANCHOxALTO    Tamaño inicial de la ventana
                  --vsync / --no-vsync  Activa o desactiva vsync
                  --metrics / --no-metrics
                                        Activa o desactiva la medición de tiempos
                  --disable ID          Desactiva un módulo por id
                  --enable ID           Activa un módulo por id
                  --priority ID=N       Cambia la prioridad de un módulo

                Ejemplos:
                  ./gradlew :demo:run --args='--frames 300'
                  ./gradlew :demo:run --args='--headless --frames 120 --hz 60'
                  ./gradlew :demo:run --args='--disable render --pause'
                  ./gradlew :demo:run --args='--priority spin=5 --list'
                """;
    }

    private static void requireSwitchWithoutValue(String name, String inline) {
        if (inline != null) {
            throw new ConfigurationException(name + " no acepta valor");
        }
    }

    private static Value value(String[] args, int index, String name, String inline) {
        if (inline != null) {
            if (inline.isEmpty()) {
                throw new ConfigurationException(name + " espera un valor");
            }
            return new Value(inline, index);
        }
        if (index + 1 >= args.length) {
            throw new ConfigurationException(name + " espera un valor");
        }
        return new Value(args[index + 1], index + 1);
    }

    private static int parseInt(String flag, String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new ConfigurationException(flag + " espera un entero, recibido '" + text + "'");
        }
    }

    private static long parseLong(String flag, String text) {
        try {
            return Long.parseLong(text.trim());
        } catch (NumberFormatException e) {
            throw new ConfigurationException(flag + " espera un entero, recibido '" + text + "'");
        }
    }

    private static double parseDouble(String flag, String text) {
        try {
            double value = Double.parseDouble(text.trim());
            if (!Double.isFinite(value)) {
                throw new ConfigurationException(flag + " espera un número finito, recibido '" + text + "'");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ConfigurationException(flag + " espera un número, recibido '" + text + "'");
        }
    }

    private record Value(String text, int index) {
    }
}
