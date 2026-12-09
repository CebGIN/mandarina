package mandarina.render;

import java.util.Objects;

/**
 * Identidad estable de un elemento interactivo de UI.
 *
 * <p>La UI es inmediata: las órdenes se reconstruyen cada frame, pero el foco,
 * el hover y el arrastre necesitan una clave que se mantenga entre frames. Esa
 * clave es el {@code UiId}.
 *
 * <p>Debe ser único dentro de la pantalla. Para menús con varias pantallas se
 * recomienda un prefijo: {@code "menu.play"}, {@code "settings.volume"}.
 *
 * @param value texto estable del identificador
 */
public record UiId(String value) {

    public UiId {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("El id de UI no puede estar vacío");
        }
    }

    /**
     * @param value texto estable del identificador
     * @return el id construido
     */
    public static UiId of(String value) {
        return new UiId(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
