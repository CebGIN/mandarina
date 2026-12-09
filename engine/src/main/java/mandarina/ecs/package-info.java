/**
 * ECS pragmático de Mandarina: entidades con generación, componentes indexados
 * por tipo y sistemas de paso fijo.
 *
 * <p>El estado vive en {@link mandarina.ecs.World}. Un
 * {@link mandarina.ecs.EntitySystem} es un módulo más del bucle que recibe el
 * mundo; no hay un scheduler separado para el ECS.
 *
 * <p>{@link mandarina.ecs.MatrixTransform} es el componente espacial canónico;
 * {@link mandarina.math.Transform} queda como atajo de compatibilidad.
 */
package mandarina.ecs;
