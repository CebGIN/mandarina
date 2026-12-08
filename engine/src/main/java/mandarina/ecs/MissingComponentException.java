package mandarina.ecs;

/** Una entidad no tiene el componente que se pidió con {@code require}. */
public final class MissingComponentException extends RuntimeException {

    /** Crea el error con la entidad y el tipo que faltaban.
     *
     * @param entity        entidad consultada
     * @param componentType componente ausente
     */
    public MissingComponentException(Entity entity, Class<?> componentType) {
        super("La entidad " + entity + " no tiene el componente " + componentType.getName());
    }
}
