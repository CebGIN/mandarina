package mandarina.ecs;

/**
 * Sistema de lógica de juego: un módulo de paso fijo que recibe el
 * {@link World}.
 *
 * <p>Se agendan en el mismo bucle que el resto de módulos y declaran su orden
 * con {@code @EngineModule(priority = ...)}. Al ser de paso fijo, son
 * deterministas y pueden compartir tier con otros sistemas; en ese caso corren
 * en paralelo y son responsables de no tocar los mismos componentes a la vez.
 */
public interface EntitySystem extends mandarina.core.Module {

    /**
     * Ejecuta un paso de lógica de juego.
     *
     * @param world mundo con entidades y componentes
     * @param step  contexto del paso fijo
     */
    void onFixedStep(World world, mandarina.core.StepContext step);
}
