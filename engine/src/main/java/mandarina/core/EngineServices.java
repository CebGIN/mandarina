package mandarina.core;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registro tipado de servicios compartidos.
 *
 * <p>Es la alternativa explícita al antiguo "saco de objetos" del motor: las
 * claves son interfaces o clases concretas registradas a mano, y
 * {@link #require(Class)} falla con un mensaje claro si falta algo. No hay
 * {@code get()} que devuelva {@code null} por sorpresa.
 *
 * <p>El motor registra por su cuenta {@link EngineControl},
 * {@code mandarina.ecs.World}, {@link Metrics} y {@link EngineConfig}. El
 * resto lo registra la aplicación antes de arrancar.
 */
public final class EngineServices {

    private final ConcurrentHashMap<Class<?>, Object> services = new ConcurrentHashMap<>();

    /** Crea un registro vacío. */
    public EngineServices() {
    }

    /**
     * Registra una implementación para un tipo. El tipo debe ser una interfaz
     * o una clase; se recomienda la interfaz para no acoplar a la
     * implementación.
     *
     * @param <T>            tipo del servicio
     * @param type           clave del servicio
     * @param implementation instancia que se registra
     * @throws ConfigurationException si ya hay un servicio para ese tipo
     */
    public <T> void register(Class<T> type, T implementation) {
        if (type == null || implementation == null) {
            throw new ConfigurationException("No se puede registrar un servicio nulo");
        }
        if (!type.isInstance(implementation)) {
            throw new ConfigurationException("La implementación " + implementation.getClass().getName()
                    + " no implementa " + type.getName());
        }
        Object previous = services.putIfAbsent(type, implementation);
        if (previous != null) {
            throw new ConfigurationException("Ya hay un servicio registrado para " + type.getName()
                    + ": " + previous.getClass().getName());
        }
    }

    /**
     * Devuelve el servicio o falla si no existe. El mensaje incluye los
     * servicios disponibles para que el error sea accionable.
     *
     * @param <T>  tipo del servicio
     * @param type clave del servicio
     * @return la implementación registrada
     */
    public <T> T require(Class<T> type) {
        Object service = services.get(type);
        if (service == null) {
            throw new MissingServiceException(type, available());
        }
        return type.cast(service);
    }

    /** Igual que {@link #require(Class)} pero añade quién lo pidió al error.
     *
     * @param <T>         tipo del servicio
     * @param type        clave del servicio
     * @param requestedBy id o nombre de quien lo pide
     * @return la implementación registrada
     */
    public <T> T require(Class<T> type, String requestedBy) {
        Object service = services.get(type);
        if (service == null) {
            throw new MissingServiceException(type, available(), requestedBy);
        }
        return type.cast(service);
    }

    /** Devuelve el servicio si existe, sin lanzar.
     *
     * @param <T>  tipo del servicio
     * @param type clave del servicio
     * @return el servicio, o vacío si no está registrado
     */
    public <T> Optional<T> find(Class<T> type) {
        return Optional.ofNullable(type.cast(services.get(type)));
    }

    /** Tipos registrados, ordenados por nombre, para diagnósticos.
     *
     * @return conjunto ordenado de tipos
     */
    public Set<Class<?>> available() {
        return new LinkedHashSet<>(services.keySet().stream()
                .sorted((a, b) -> a.getName().compareTo(b.getName()))
                .toList());
    }

    /** Indica si hay un servicio registrado para el tipo.
     *
     * @param type clave consultada
     * @return {@code true} si existe
     */
    public boolean contains(Class<?> type) {
        return services.containsKey(type);
    }
}
