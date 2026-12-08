/**
 * ECS pragmático de Mandarina: entidades con generación, componentes indexados
 * por tipo y sistemas de paso fijo.
 *
 * <p>El estado vive en {@link mandarina.ecs.World}. Un
 * {@link mandarina.ecs.EntitySystem} es un módulo más del bucle que recibe el
 * mundo; no hay un scheduler separado para el ECS.
 */
package mandarina.ecs;
