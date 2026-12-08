package mandarina.core;

/**
 * Contexto de un paso de simulación.
 *
 * @param frame         índice del frame actual (empieza en 0)
 * @param step          índice del paso dentro del frame (empieza en 0)
 * @param steps         total de pasos que se ejecutan en este frame
 * @param deltaSeconds  tamaño fijo del paso, en segundos
 * @param alpha         fracción del siguiente paso ya acumulada, en {@code [0, 1)}
 */
public record StepContext(long frame, int step, int steps, double deltaSeconds, double alpha) {
}
