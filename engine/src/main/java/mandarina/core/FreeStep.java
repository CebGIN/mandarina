package mandarina.core;

/**
 * Módulo que se ejecuta una vez por frame con el tiempo real transcurrido.
 *
 * <p>Es la cadencia de render, entrada, animaciones visuales y métricas. No
 * avanza la simulación: si el frame tardó 16 ms, recibe 0.016; si la
 * simulación dio tres pasos fijos, sigue recibiendo una sola llamada.
 */
public interface FreeStep extends Module {

    /**
     * Ejecuta la actualización libre del frame.
     *
     * @param frame contexto del frame con delta real, alpha, pausa y escala
     */
    void onFrame(FrameContext frame);
}
