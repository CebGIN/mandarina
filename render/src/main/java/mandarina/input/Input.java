package mandarina.input;

import java.util.List;
import java.util.Objects;

/**
 * Consulta de entrada por acción: {@code "forward"}, {@code "jump"},
 * {@code "shoot"}.
 *
 * <p>Envuelve un {@link InputSource} y un {@link InputMap}. Los controles del
 * juego no dependen de códigos de GLFW ni de qué tecla concreta se eligió; solo
 * preguntan por la acción. Las consultas directas por {@link Key} y
 * {@link MouseButton} siguen disponibles para casos puntuales.
 *
 * <p>El estado "pulsado en este frame" lo limpia el renderer al final del
 * frame. Si consultas después del renderer, verás el estado ya limpio.
 */
public final class Input {

    private final InputSource source;
    private final InputMap map;

    /**
     * @param source fuente de estado (normalmente la ventana)
     * @param map    acciones y sus teclas
     */
    public Input(InputSource source, InputMap map) {
        this.source = Objects.requireNonNull(source, "source");
        this.map = Objects.requireNonNull(map, "map");
    }

    /** @return el mapa de acciones asociado */
    public InputMap map() {
        return map;
    }

    /**
     * Indica si alguna tecla o botón de la acción está mantenido.
     *
     * @param action nombre definido en el {@link InputMap}
     * @return {@code true} si la acción está activa
     * @throws IllegalArgumentException si la acción no está definida
     */
    public boolean isDown(String action) {
        requireAction(action);
        for (Key key : map.keys(action)) {
            if (source.isKeyDown(key)) {
                return true;
            }
        }
        for (MouseButton button : map.mouseButtons(action)) {
            if (source.isMouseDown(button)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Indica si alguna tecla o botón de la acción se pulsó en este frame.
     *
     * @param action nombre definido en el {@link InputMap}
     * @return {@code true} si hubo una pulsación nueva
     * @throws IllegalArgumentException si la acción no está definida
     */
    public boolean wasPressed(String action) {
        requireAction(action);
        for (Key key : map.keys(action)) {
            if (source.wasKeyPressed(key)) {
                return true;
            }
        }
        for (MouseButton button : map.mouseButtons(action)) {
            if (source.wasMousePressed(button)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Eje discreto entre dos acciones: {@code +1} si solo la positiva está
     * activa, {@code -1} si solo la negativa y {@code 0} si ninguna o ambas.
     *
     * <p>Es el atajo habitual para movimiento:
     * {@code input.axis("move.left", "move.right")}.
     *
     * @param negative acción que resta
     * @param positive acción que suma
     * @return un valor en {@code [-1, 1]}
     */
    public float axis(String negative, String positive) {
        float value = 0;
        if (isDown(positive)) {
            value += 1;
        }
        if (isDown(negative)) {
            value -= 1;
        }
        return value;
    }

    /**
     * @param key tecla consultada
     * @return {@code true} si está mantenida
     */
    public boolean isKeyDown(Key key) {
        return source.isKeyDown(Objects.requireNonNull(key, "key"));
    }

    /**
     * @param key tecla consultada
     * @return {@code true} si se pulsó en este frame
     */
    public boolean wasKeyPressed(Key key) {
        return source.wasKeyPressed(Objects.requireNonNull(key, "key"));
    }

    /**
     * @param button botón consultado
     * @return {@code true} si está mantenido
     */
    public boolean isMouseDown(MouseButton button) {
        return source.isMouseDown(Objects.requireNonNull(button, "button"));
    }

    /**
     * @param button botón consultado
     * @return {@code true} si se pulsó en este frame
     */
    public boolean wasMousePressed(MouseButton button) {
        return source.wasMousePressed(Objects.requireNonNull(button, "button"));
    }

    /**
     * @param button botón consultado
     * @return {@code true} si se soltó en este frame
     */
    public boolean wasMouseReleased(MouseButton button) {
        return source.wasMouseReleased(Objects.requireNonNull(button, "button"));
    }

    /** @return posición X del cursor en coordenadas de framebuffer */
    public float mouseX() {
        return source.mouseX();
    }

    /** @return posición Y del cursor en coordenadas de framebuffer */
    public float mouseY() {
        return source.mouseY();
    }

    /** @return movimiento horizontal del cursor en este frame */
    public float mouseDeltaX() {
        return source.mouseDeltaX();
    }

    /** @return movimiento vertical del cursor en este frame */
    public float mouseDeltaY() {
        return source.mouseDeltaY();
    }

    /** @return desplazamiento de la rueda en este frame */
    public float scrollDelta() {
        return source.scrollDelta();
    }

    /**
     * Captura o libera el cursor. En una vista en primera persona se captura al
     * entrar en el juego y se libera al abrir un menú.
     *
     * @param captured {@code true} para ocultar y bloquear el cursor
     */
    public void setCursorCaptured(boolean captured) {
        source.setCursorCaptured(captured);
    }

    /** @return {@code true} si el cursor está capturado */
    public boolean isCursorCaptured() {
        return source.isCursorCaptured();
    }

    private void requireAction(String action) {
        if (!map.has(action)) {
            List<String> available = map.actions().stream().toList();
            throw new IllegalArgumentException("La acción '" + action
                    + "' no está definida en el InputMap. Acciones disponibles: " + available);
        }
    }
}
