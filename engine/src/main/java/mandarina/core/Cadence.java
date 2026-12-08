package mandarina.core;

/**
 * Cadencia con la que el bucle ejecuta un módulo.
 *
 * <ul>
 *   <li>{@link #FIXED}: simulación a paso fijo. Recibe siempre el mismo
 *       {@code deltaSeconds} y puede ejecutarse varias veces por frame.</li>
 *   <li>{@link #FREE}: una vez por frame, con el tiempo real transcurrido.
 *       Es la cadencia del render, la entrada y las métricas.</li>
 * </ul>
 */
public enum Cadence {
    /** Simulación a paso fijo; puede ejecutarse varias veces por frame. */
    FIXED,
    /** Una llamada por frame con el tiempo real. */
    FREE
}
