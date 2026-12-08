package mandarina.core;

import java.io.PrintStream;

/**
 * Salida del motor y de la demo, con etiquetas y sin dependencias.
 *
 * <p>Las trazas van a {@code stdout} y los avisos/errores a {@code stderr}. Los
 * streams se resuelven en cada llamada, así que redirigir {@code System.out} o
 * {@code System.err} en un test sigue funcionando.
 */
public final class EngineLog {

    private static final Object LOCK = new Object();

    private static PrintStream out;
    private static PrintStream err;
    private static volatile boolean quiet;

    private EngineLog() {
    }

    /** Redirige la salida del motor; {@code null} vuelve a los streams del sistema.
     *
     * @param newOut nuevo {@code stdout}, o {@code null}
     * @param newErr nuevo {@code stderr}, o {@code null}
     */
    public static void redirect(PrintStream newOut, PrintStream newErr) {
        synchronized (LOCK) {
            out = newOut;
            err = newErr;
        }
    }

    /** Silencia información y avisos; los errores nunca se silencian.
     *
     * @param value si se silencia la salida informativa
     */
    public static void setQuiet(boolean value) {
        quiet = value;
    }

    /** Escribe una línea informativa en {@code stdout}.
     *
     * @param tag     etiqueta de origen
     * @param message mensaje
     */
    public static void info(String tag, String message) {
        if (quiet) {
            return;
        }
        PrintStream stream = out();
        synchronized (LOCK) {
            stream.println("[" + tag + "] " + message);
        }
    }

    /** Escribe un aviso en {@code stderr}.
     *
     * @param tag     etiqueta de origen
     * @param message mensaje
     */
    public static void warn(String tag, String message) {
        if (quiet) {
            return;
        }
        writeError("aviso", tag, message, null);
    }

    /** Escribe un error sin causa.
     *
     * @param tag     etiqueta de origen
     * @param message mensaje
     */
    public static void error(String tag, String message) {
        writeError("error", tag, message, null);
    }

    /** Escribe un error con su stack trace.
     *
     * @param tag     etiqueta de origen
     * @param message mensaje
     * @param cause   causa original
     */
    public static void error(String tag, String message, Throwable cause) {
        writeError("error", tag, message, cause);
    }

    private static void writeError(String level, String tag, String message, Throwable cause) {
        PrintStream stream = err();
        String head = "[" + tag + "] " + level + ": " + message;
        if (cause != null) {
            head += " (" + cause.getClass().getSimpleName()
                    + (cause.getMessage() == null ? "" : ": " + cause.getMessage()) + ")";
        }
        synchronized (LOCK) {
            stream.println(head);
            if (cause != null) {
                cause.printStackTrace(stream);
            }
        }
    }

    private static PrintStream out() {
        synchronized (LOCK) {
            return out != null ? out : System.out;
        }
    }

    private static PrintStream err() {
        synchronized (LOCK) {
            return err != null ? err : System.err;
        }
    }
}
