package mandarina.core;

/**
 * Contexto de un frame para los módulos de cadencia libre.
 *
 * @param frame              índice del frame actual (empieza en 0)
 * @param frameDeltaSeconds  tiempo real del frame, sin escalar
 * @param alpha              fracción del siguiente paso de simulación ya acumulada
 * @param elapsedSeconds     tiempo real total desde que arrancó el motor
 * @param paused             si la simulación está en pausa
 * @param timeScale          escala de tiempo aplicada a la simulación
 */
public record FrameContext(long frame, double frameDeltaSeconds, double alpha,
                           double elapsedSeconds, boolean paused, double timeScale) {
}
