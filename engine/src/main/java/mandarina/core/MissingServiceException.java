package mandarina.core;

import java.util.Set;
import java.util.stream.Collectors;

/** Un módulo pidió un servicio que nadie registró. */
public final class MissingServiceException extends EngineException {

    private final Class<?> requested;

    MissingServiceException(Class<?> requested, Set<Class<?>> available) {
        this(requested, available, null);
    }

    MissingServiceException(Class<?> requested, Set<Class<?>> available, String requestedBy) {
        super(buildMessage(requested, available, requestedBy));
        this.requested = requested;
    }

    /** @return el tipo de servicio que faltaba */
    public Class<?> requested() {
        return requested;
    }

    private static String buildMessage(Class<?> requested, Set<Class<?>> available, String requestedBy) {
        String quien = requestedBy == null ? "" : " (lo pidió " + requestedBy + ")";
        String disponibles = available.isEmpty()
                ? "ninguno"
                : available.stream().map(Class::getName).collect(Collectors.joining(", "));
        return "No hay servicio registrado para " + requested.getName() + quien
                + ". Servicios disponibles: " + disponibles
                + ". Regístralo con services.register(...) antes de arrancar.";
    }
}
