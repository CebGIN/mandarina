package mandarina.core;

/** Descripción pública de una pieza instalada, útil para {@code --list} y diagnósticos.
 *
 * @param id       id estable del módulo
 * @param priority prioridad efectiva (puede venir de la configuración)
 * @param cadence  cadencia declarada
 * @param enabled  si sigue activo; un módulo que falló queda desactivado
 */
public record ModuleInfo(String id, int priority, Cadence cadence, boolean enabled) {
}
