package mandarina.core;

/**
 * Resumen de lo que hizo un frame.
 *
 * @param frame  índice del frame
 * @param steps  pasos de simulación ejecutados
 * @param calls  actualizaciones de módulos ejecutadas (fijas y libres)
 * @param alpha  fracción acumulada del siguiente paso
 * @param paused si la simulación estaba en pausa
 */
public record FrameReport(long frame, int steps, int calls, double alpha, boolean paused) {
}
