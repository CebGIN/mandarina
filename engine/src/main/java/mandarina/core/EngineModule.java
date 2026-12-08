package mandarina.core;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declara los metadatos de una pieza del bucle.
 *
 * <p>La anotación es deliberadamente pequeña: identidad, orden y si el
 * procesador puede instalarla automáticamente. La cadencia no se declara aquí,
 * sino implementando {@link FixedStep} o {@link FreeStep} (o
 * {@code mandarina.ecs.EntitySystem}).
 *
 * <p>El procesador de anotaciones lee esta anotación en tiempo de compilación
 * y genera un registro con {@code new} directo para las clases con constructor
 * público sin argumentos. No hay escaneo de classpath ni reflexión de
 * descubrimiento.
 *
 * <p>Ejemplo:
 * <pre>{@code
 * @EngineModule(id = "render", priority = 1000, autoInstall = false)
 * public final class Renderer3D implements FreeStep { ... }
 * }</pre>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface EngineModule {

    /**
     * Identidad estable de la pieza. Se usa en la configuración, en los flags
     * de línea de comandos, en las métricas y para añadir o quitar en caliente.
     * Debe ser única dentro de un mismo motor.
     *
     * @return id estable del módulo
     */
    String id();

    /**
     * Orden dentro del bucle: los valores menores se ejecutan antes. Las
     * piezas con exactamente la misma prioridad son elegibles para ejecutarse
     * en paralelo, siempre que compartan cadencia.
     *
     * @return prioridad por defecto
     */
    int priority() default 0;

    /**
     * Si el procesador debe instalar la clase automáticamente. Solo es posible
     * cuando existe un constructor público sin argumentos. Las piezas que
     * necesitan dependencias en el constructor se marcan con {@code false} y
     * se instalan a mano en el arranque.
     *
     * @return {@code true} si el procesador puede instanciarla
     */
    boolean autoInstall() default true;
}
