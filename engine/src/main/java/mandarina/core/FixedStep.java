package mandarina.core;

/**
 * Módulo de simulación a paso fijo.
 *
 * <p>El motor lo ejecuta {@code floor(tiempoAcumulado / pasoFijo)} veces por
 * frame, siempre con el mismo {@code deltaSeconds}. Es la cadencia correcta
 * para física, lógica de juego y cualquier integración numérica que deba ser
 * reproducible.
 */
public interface FixedStep extends Module {

    /**
     * Ejecuta un paso de simulación.
     *
     * @param step contexto del paso: frame, índice de paso, total de pasos,
     *             delta fijo y alpha para interpolación
     */
    void onFixedStep(StepContext step);
}
