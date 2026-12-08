package mandarina.core;

/**
 * Operaciones de control que un módulo puede usar sin conocer la clase
 * {@link Engine}.
 *
 * <p>El motor registra esta interfaz en {@link EngineServices}, así que un
 * módulo la obtiene con {@code services.require(EngineControl.class)}. Es el
 * camino tipado para pedir el apagado, pausar, cambiar la escala de tiempo o
 * añadir/quitar una pieza en caliente.
 */
public interface EngineControl {

    /** Pide que el bucle termine después del frame actual. */
    void requestShutdown();

    /** @return si la simulación está en pausa */
    boolean isPaused();

    /** Pausa la simulación; los módulos libres siguen ejecutándose. */
    void pause();

    /** Reanuda la simulación. */
    void resume();

    /** Alterna entre pausa y reanudación. */
    default void togglePause() {
        if (isPaused()) {
            resume();
        } else {
            pause();
        }
    }

    /** Escala aplicada al tiempo de simulación. {@code 0} congela la simulación.
     *
     * @param scale factor >= 0
     */
    void timeScale(double scale);

    /** Devuelve la escala de tiempo actual.
     *
     * @return factor aplicado a la simulación
     */
    double timeScale();

    /**
     * Si la simulación está en pausa, ejecuta exactamente un paso en el
     * siguiente frame. Si no está en pausa, no tiene efecto adicional.
     */
    void stepOnce();

    /**
     * Añade una pieza en caliente. Se aplica en la frontera del siguiente
     * frame, nunca en medio de uno.
     *
     * @param module pieza a añadir
     */
    void add(Module module);

    /**
     * Quita una pieza por id en la frontera del siguiente frame.
     *
     * @param id id del módulo
     * @return {@code true} si la pieza existía o estaba pendiente de alta
     */
    boolean remove(String id);

    /** Indica si una pieza está instalada o pendiente de alta.
     *
     * @param id id del módulo
     * @return {@code true} si existe o está pendiente
     */
    boolean hasModule(String id);
}
