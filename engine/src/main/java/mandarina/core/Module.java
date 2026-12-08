package mandarina.core;

/**
 * Contrato mínimo de toda pieza que el bucle puede agendar.
 *
 * <p>Un módulo no decide cuándo se ejecuta: declara su cadencia implementando
 * {@link FixedStep}, {@link FreeStep} o {@code mandarina.ecs.EntitySystem}, y
 * el motor lo ordena por prioridad. El ciclo de vida es
 * {@link #onStart(EngineServices)}, las actualizaciones y {@link #onStop()}.
 *
 * <p>{@link #onStart(EngineServices)} y {@link #onStop()} se llaman en el hilo
 * del bucle. Las actualizaciones también, salvo que el módulo comparta
 * prioridad con otro: en ese caso el tier se reparte entre workers y el módulo
 * debe ser seguro entre hilos.
 */
public interface Module {

    /**
     * Se llama una vez, antes del primer frame. Es el lugar para pedir
     * dependencias con {@link EngineServices#require(Class)} y abrir recursos.
     *
     * @param services registro de servicios del motor
     */
    default void onStart(EngineServices services) {
    }

    /**
     * Se llama una vez durante el apagado, después de la última actualización.
     * Un módulo que falló también recibe esta llamada: es su única oportunidad
     * de liberar lo que haya abierto.
     */
    default void onStop() {
    }
}
