/**
 * Núcleo del motor: el bucle, el contrato de módulos, los servicios tipados, la
 * configuración y las métricas.
 *
 * <p>Este paquete no depende de OpenGL ni de la aplicación. La única entrada es
 * {@link mandarina.core.Engine}: se construye con una
 * {@link mandarina.core.EngineConfig}, se le instalan piezas y se llama a
 * {@code run()} o a {@code tick(dt)}.
 */
package mandarina.core;
