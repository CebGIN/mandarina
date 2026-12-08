package mandarina.ecs;

/**
 * Identificador estable de una entidad.
 *
 * <p>El par {@code (id, generation)} evita el clásico error de seguir usando
 * una referencia a una entidad destruida: cuando el id se reutiliza, la
 * generación cambia y el {@link World} rechaza la entidad vieja.
 *
 * @param id         índice interno de la entidad
 * @param generation versión de esa entidad; cambia al reciclar el id
 */
public record Entity(int id, int generation) {

    /** Valida los componentes del identificador.
     *
     * @param id         índice interno; no negativo
     * @param generation generación; al menos 1
     */
    public Entity {
        if (id < 0) {
            throw new IllegalArgumentException("El id de una entidad no puede ser negativo: " + id);
        }
        if (generation < 1) {
            throw new IllegalArgumentException("La generación de una entidad debe ser >= 1: " + generation);
        }
    }
}
