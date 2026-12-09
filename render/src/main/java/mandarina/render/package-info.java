/**
 * Módulo de render opcional: ventana GLFW, contexto OpenGL 3.3, cámara, cubos y
 * overlay de métricas.
 *
 * <p>Instala {@link mandarina.render.WindowModule},
 * {@link mandarina.input.InputModule},
 * {@link mandarina.render.OrbitCameraController} y
 * {@link mandarina.render.Renderer3D} en prioridades distintas para que cada
 * uno corra en su propio tier del bucle. El núcleo no depende de este paquete.
 */
package mandarina.render;
