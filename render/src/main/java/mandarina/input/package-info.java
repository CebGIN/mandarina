/**
 * Entrada genérica por acciones: teclas, botones y captura del cursor.
 *
 * <p>El juego pregunta por {@code "forward"} o {@code "jump"}, no por el código
 * de una tecla. {@link mandarina.input.InputMap} define las asociaciones y
 * {@link mandarina.input.Input} las consulta. La fuente real de estado es la
 * ventana de {@code mandarina.render}; este paquete no importa GLFW.
 */
package mandarina.input;
