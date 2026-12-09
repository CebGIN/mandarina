package mandarina.input;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Asocia nombres de acción con teclas y botones del ratón.
 *
 * <p>Una acción puede tener varias teclas: {@code "forward"} puede responder a
 * {@code W} y a {@code UP}. La misma tecla puede pertenecer a varias acciones.
 * El mapa es inmutable una vez construido y se comparte entre el juego y los
 * controles de cámara.
 *
 * <pre>{@code
 * InputMap map = InputMap.builder()
 *         .bind("forward", Key.W, Key.UP)
 *         .bind("back", Key.S, Key.DOWN)
 *         .bind("jump", Key.SPACE)
 *         .bindMouse("shoot", MouseButton.LEFT)
 *         .build();
 * }</pre>
 */
public final class InputMap {

    private final Map<String, List<Key>> keys;
    private final Map<String, List<MouseButton>> mouseButtons;
    private final Set<String> actions;

    private InputMap(Builder builder) {
        Map<String, List<Key>> keyCopy = new LinkedHashMap<>();
        builder.keys.forEach((action, bound) -> keyCopy.put(action, List.copyOf(bound)));
        Map<String, List<MouseButton>> buttonCopy = new LinkedHashMap<>();
        builder.mouseButtons.forEach((action, bound) -> buttonCopy.put(action, List.copyOf(bound)));

        this.keys = Collections.unmodifiableMap(keyCopy);
        this.mouseButtons = Collections.unmodifiableMap(buttonCopy);

        Set<String> all = new LinkedHashSet<>(keyCopy.keySet());
        all.addAll(buttonCopy.keySet());
        this.actions = Collections.unmodifiableSet(all);
    }

    /** @return un builder vacío */
    public static Builder builder() {
        return new Builder();
    }

    /** @return un mapa sin acciones; toda consulta por acción fallará */
    public static InputMap empty() {
        return builder().build();
    }

    /**
     * @param action nombre de la acción
     * @return las teclas asociadas, o una lista vacía
     */
    public List<Key> keys(String action) {
        return keys.getOrDefault(action, List.of());
    }

    /**
     * @param action nombre de la acción
     * @return los botones asociados, o una lista vacía
     */
    public List<MouseButton> mouseButtons(String action) {
        return mouseButtons.getOrDefault(action, List.of());
    }

    /**
     * @param action nombre de la acción
     * @return {@code true} si la acción está definida
     */
    public boolean has(String action) {
        return actions.contains(action);
    }

    /** @return todas las acciones, en orden de definición */
    public Set<String> actions() {
        return actions;
    }

    /** Constructor de {@link InputMap}. */
    public static final class Builder {

        private final Map<String, LinkedHashSet<Key>> keys = new LinkedHashMap<>();
        private final Map<String, LinkedHashSet<MouseButton>> mouseButtons = new LinkedHashMap<>();

        private Builder() {
        }

        /**
         * Asocia una o más teclas a una acción. Las llamadas sucesivas para la
         * misma acción acumulan teclas sin duplicarlas.
         *
         * @param action nombre de la acción
         * @param keys   teclas que la activan
         * @return este builder
         * @throws IllegalArgumentException si la acción está vacía o no hay teclas
         */
        public Builder bind(String action, Key... keys) {
            validateAction(action);
            if (keys == null || keys.length == 0) {
                throw new IllegalArgumentException("La acción '" + action + "' necesita al menos una tecla");
            }
            LinkedHashSet<Key> set = this.keys.computeIfAbsent(action, ignored -> new LinkedHashSet<>());
            for (Key key : keys) {
                set.add(Objects.requireNonNull(key, "tecla nula para la acción '" + action + "'"));
            }
            return this;
        }

        /**
         * Asocia uno o más botones del ratón a una acción.
         *
         * @param action  nombre de la acción
         * @param buttons botones que la activan
         * @return este builder
         * @throws IllegalArgumentException si la acción está vacía o no hay botones
         */
        public Builder bindMouse(String action, MouseButton... buttons) {
            validateAction(action);
            if (buttons == null || buttons.length == 0) {
                throw new IllegalArgumentException("La acción '" + action + "' necesita al menos un botón");
            }
            LinkedHashSet<MouseButton> set = this.mouseButtons.computeIfAbsent(action, ignored -> new LinkedHashSet<>());
            for (MouseButton button : buttons) {
                set.add(Objects.requireNonNull(button, "botón nulo para la acción '" + action + "'"));
            }
            return this;
        }

        /** @return el mapa inmutable */
        public InputMap build() {
            return new InputMap(this);
        }

        private static void validateAction(String action) {
            if (action == null || action.isBlank()) {
                throw new IllegalArgumentException("El nombre de la acción no puede estar vacío");
            }
        }
    }
}
