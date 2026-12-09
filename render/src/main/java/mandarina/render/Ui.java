package mandarina.render;

import mandarina.math.Vec4;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * UI inmediata en espacio de pantalla: texto, rectángulos, imágenes y widgets.
 *
 * <p>Las órdenes se acumulan durante el frame y {@link Renderer3D} las dibuja
 * después de las mallas y los sprites. {@link UiModule} limpia la lista al
 * principio de la fase libre; los módulos que construyan UI deben ejecutarse
 * después de su prioridad (970) y antes del render (1000).
 *
 * <p>Coordenadas: origen arriba a la izquierda, X a la derecha e Y hacia abajo,
 * en píxeles. Los métodos con {@link Anchor} recalculan la posición con el
 * tamaño actual de la ventana, así que sobreviven a un redimensionado.
 *
 * <p>Los widgets usan {@link UiId} para conservar foco, hover y arrastre entre
 * frames. {@link #interact(UiId, UiRect)} devuelve el estado del frame y
 * {@link #button} / {@link #toggle} / {@link #slider} dibujan sobre él.
 *
 * <p>El texto usa la fuente bitmap 5x7 incluida; se convierte a mayúsculas.
 * Las órdenes se agrupan por {@link UiLayer} y se dibujan en orden de enum.
 */
public final class Ui {

    private final Map<UiLayer, List<Command>> layers = new EnumMap<>(UiLayer.class);
    private final List<UiId> focusOrder = new ArrayList<>();
    private final List<UiId> previousFocusOrder = new ArrayList<>();

    private UiLayer layer = UiLayer.DEFAULT;
    private UiInput input = UiInput.NONE;
    private UiStyle style = UiStyle.defaults();
    private UiId hoveredId;
    private UiId activeId;
    private UiId focusedId;
    private boolean activationPending;
    private boolean modal;
    private boolean wantsMouse;
    private boolean wantsKeyboard;

    /** Crea una UI vacía. */
    public Ui() {
        for (UiLayer value : UiLayer.values()) {
            layers.put(value, new ArrayList<>());
        }
    }

    /**
     * Prepara la UI para un frame: limpia órdenes, captura la entrada y procesa
     * el foco de teclado del frame anterior.
     *
     * @param input instantánea de entrada; nunca nula
     */
    public void beginFrame(UiInput input) {
        Objects.requireNonNull(input, "input");
        clear();
        this.input = input;
        this.modal = false;
        this.wantsMouse = false;
        this.wantsKeyboard = false;
        this.hoveredId = null;
        this.activationPending = false;

        previousFocusOrder.clear();
        previousFocusOrder.addAll(focusOrder);
        focusOrder.clear();

        if (input.tabPressed()) {
            moveFocus(input.shiftDown() ? -1 : 1);
        }
        if ((input.enterPressed() || input.spacePressed()) && focusedId != null) {
            activationPending = true;
        }
        if (!input.mouseDown() && !input.mouseReleased()) {
            activeId = null;
        }
    }

    /** Borra todas las órdenes y vuelve a la capa por defecto. */
    public void clear() {
        for (List<Command> commands : layers.values()) {
            commands.clear();
        }
        layer = UiLayer.DEFAULT;
    }

    /** @return la capa en la que se añaden las próximas órdenes */
    public UiLayer layer() {
        return layer;
    }

    /**
     * Cambia la capa de las próximas órdenes.
     *
     * @param layer capa de destino
     */
    public void layer(UiLayer layer) {
        this.layer = Objects.requireNonNull(layer, "layer");
    }

    /** @return el estilo actual de los widgets */
    public UiStyle style() {
        return style;
    }

    /**
     * Cambia el estilo de los próximos widgets.
     *
     * @param style estilo de UI
     */
    public void style(UiStyle style) {
        this.style = Objects.requireNonNull(style, "style");
    }

    /**
     * Marca la UI como modal: bloquea ratón y teclado aunque el cursor no esté
     * sobre un widget. Hay que llamarlo en cada frame mientras el menú esté
     * abierto.
     *
     * @param modal {@code true} para capturar la entrada
     */
    public void modal(boolean modal) {
        this.modal = modal;
        if (modal) {
            wantsMouse = true;
            wantsKeyboard = true;
        }
    }

    /** @return {@code true} si la UI se marcó como modal en este frame */
    public boolean modal() {
        return modal;
    }

    /** @return {@code true} si el juego debería ignorar el ratón este frame */
    public boolean wantsMouse() {
        return wantsMouse;
    }

    /** @return {@code true} si el juego debería ignorar el teclado este frame */
    public boolean wantsKeyboard() {
        return wantsKeyboard;
    }

    /** @return el widget con el foco de teclado, si hay alguno */
    public Optional<UiId> focusedId() {
        return Optional.ofNullable(focusedId);
    }

    /**
     * @param id identificador consultado
     * @return {@code true} si tiene el foco
     */
    public boolean isFocused(UiId id) {
        return Objects.requireNonNull(id, "id").equals(focusedId);
    }

    /**
     * @param id identificador consultado
     * @return {@code true} si el cursor está encima
     */
    public boolean isHovered(UiId id) {
        return Objects.requireNonNull(id, "id").equals(hoveredId);
    }

    /**
     * Da el foco a un widget por id. Útil al abrir un menú.
     *
     * @param id identificador del widget
     */
    public void focus(UiId id) {
        this.focusedId = Objects.requireNonNull(id, "id");
        this.wantsKeyboard = true;
    }

    /** Quita el foco de teclado. */
    public void clearFocus() {
        this.focusedId = null;
        this.activationPending = false;
    }

    /**
     * Añade texto alineado desde la esquina superior izquierda.
     *
     * @param text  texto; se convierte a mayúsculas
     * @param x     coordenada X en píxeles
     * @param y     coordenada Y en píxeles
     * @param scale escala de la fuente; 1.0 equivale a 5x7 píxeles por glifo
     * @param color color RGBA
     */
    public void text(String text, float x, float y, float scale, Vec4 color) {
        add(new Text(text, Anchor.TOP_LEFT, x, y, scale, color));
    }

    /**
     * Añade texto usando un ancla.
     *
     * @param text    texto; se convierte a mayúsculas
     * @param anchor  punto de referencia
     * @param offsetX desplazamiento desde el ancla
     * @param offsetY desplazamiento desde el ancla
     * @param scale   escala de la fuente
     * @param color   color RGBA
     */
    public void text(String text, Anchor anchor, float offsetX, float offsetY, float scale, Vec4 color) {
        add(new Text(text, anchor, offsetX, offsetY, scale, color));
    }

    /**
     * Añade texto centrado dentro de un rectángulo.
     *
     * @param text  texto
     * @param rect  rectángulo contenedor
     * @param scale escala de la fuente
     * @param color color RGBA
     */
    public void textCentered(String text, UiRect rect, float scale, Vec4 color) {
        Objects.requireNonNull(rect, "rect");
        String value = Objects.requireNonNull(text, "text").toUpperCase(Locale.ROOT);
        float width = BitmapFont.textWidth(value, scale);
        float height = BitmapFont.textHeight(scale);
        float x = rect.x() + (rect.width() - width) * 0.5f;
        float y = rect.y() + (rect.height() - height) * 0.5f;
        text(text, x, y, scale, color);
    }

    /**
     * Añade un rectángulo de color desde la esquina superior izquierda.
     *
     * @param x      coordenada X en píxeles
     * @param y      coordenada Y en píxeles
     * @param width  ancho en píxeles
     * @param height alto en píxeles
     * @param color  color RGBA
     */
    public void rect(float x, float y, float width, float height, Vec4 color) {
        add(new Rect(Anchor.TOP_LEFT, x, y, width, height, color));
    }

    /**
     * Añade un rectángulo de color.
     *
     * @param rect  rectángulo en píxeles
     * @param color color RGBA
     */
    public void rect(UiRect rect, Vec4 color) {
        Objects.requireNonNull(rect, "rect");
        if (rect.width() <= 0 || rect.height() <= 0) {
            return;
        }
        rect(rect.x(), rect.y(), rect.width(), rect.height(), color);
    }

    /**
     * Dibuja un borde de un rectángulo.
     *
     * @param rect      rectángulo
     * @param color     color RGBA
     * @param thickness grosor en píxeles
     */
    public void border(UiRect rect, Vec4 color, float thickness) {
        Objects.requireNonNull(rect, "rect");
        if (!Float.isFinite(thickness) || thickness <= 0) {
            throw new IllegalArgumentException("El grosor del borde debe ser finito y positivo: "
                    + thickness);
        }
        if (rect.width() <= 0 || rect.height() <= 0) {
            return;
        }
        float t = Math.min(thickness, Math.min(rect.width(), rect.height()) * 0.5f);
        if (t <= 0) {
            return;
        }
        rect(rect.x(), rect.y(), rect.width(), t, color);
        rect(rect.x(), rect.bottom() - t, rect.width(), t, color);
        float sideHeight = rect.height() - 2 * t;
        if (sideHeight > 0) {
            rect(rect.x(), rect.y() + t, t, sideHeight, color);
            rect(rect.right() - t, rect.y() + t, t, sideHeight, color);
        }
    }

    /**
     * Añade un rectángulo usando un ancla.
     *
     * @param anchor  punto de referencia
     * @param offsetX desplazamiento desde el ancla
     * @param offsetY desplazamiento desde el ancla
     * @param width   ancho en píxeles
     * @param height  alto en píxeles
     * @param color   color RGBA
     */
    public void rect(Anchor anchor, float offsetX, float offsetY, float width, float height, Vec4 color) {
        add(new Rect(anchor, offsetX, offsetY, width, height, color));
    }

    /**
     * Añade una imagen desde la esquina superior izquierda.
     *
     * @param texture textura CPU
     * @param x       coordenada X en píxeles
     * @param y       coordenada Y en píxeles
     * @param width   ancho en píxeles
     * @param height  alto en píxeles
     */
    public void image(TextureData texture, float x, float y, float width, float height) {
        image(texture, Anchor.TOP_LEFT, x, y, width, height, new Vec4(1, 1, 1, 1));
    }

    /**
     * Añade una imagen teñida desde la esquina superior izquierda.
     *
     * @param texture textura CPU
     * @param x       coordenada X en píxeles
     * @param y       coordenada Y en píxeles
     * @param width   ancho en píxeles
     * @param height  alto en píxeles
     * @param tint    color RGBA multiplicativo
     */
    public void image(TextureData texture, float x, float y, float width, float height, Vec4 tint) {
        add(new Image(texture, Anchor.TOP_LEFT, x, y, width, height, tint));
    }

    /**
     * Añade una imagen usando un ancla.
     *
     * @param texture textura CPU
     * @param anchor  punto de referencia
     * @param offsetX desplazamiento desde el ancla
     * @param offsetY desplazamiento desde el ancla
     * @param width   ancho en píxeles
     * @param height  alto en píxeles
     * @param tint    color RGBA multiplicativo
     */
    public void image(TextureData texture, Anchor anchor, float offsetX, float offsetY,
                      float width, float height, Vec4 tint) {
        add(new Image(texture, anchor, offsetX, offsetY, width, height, tint));
    }

    /**
     * Interactúa con un widget sin dibujarlo. Es la base para widgets propios.
     *
     * @param id   identidad estable
     * @param rect área interactiva
     * @return el estado de interacción del frame
     */
    public UiInteraction interact(UiId id, UiRect rect) {
        return interact(id, rect, true);
    }

    /**
     * Interactúa con un widget sin dibujarlo.
     *
     * @param id      identidad estable
     * @param rect    área interactiva
     * @param enabled si el widget acepta entrada
     * @return el estado de interacción del frame
     */
    public UiInteraction interact(UiId id, UiRect rect, boolean enabled) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(rect, "rect");

        if (enabled && !focusOrder.contains(id)) {
            focusOrder.add(id);
        }

        boolean pointerHovered = enabled
                && !input.cursorCaptured()
                && rect.contains(input.mouseX(), input.mouseY());
        if (pointerHovered) {
            hoveredId = id;
        }

        boolean focused = enabled && id.equals(focusedId);
        boolean pressed = false;
        boolean held = false;
        boolean released = false;
        boolean clicked = false;

        if (enabled) {
            if (pointerHovered && input.mousePressed()) {
                activeId = id;
                focusedId = id;
                pressed = true;
                wantsMouse = true;
            }
            if (id.equals(activeId) && input.mouseDown()) {
                held = true;
                wantsMouse = true;
            }
            if (id.equals(activeId) && input.mouseReleased()) {
                released = true;
                clicked = pointerHovered;
                activeId = null;
            }
            if (focused && activationPending) {
                clicked = true;
                pressed = true;
                activationPending = false;
                wantsKeyboard = true;
            }
        }

        focused = enabled && id.equals(focusedId);
        if (pointerHovered || pressed || held) {
            wantsMouse = true;
        }
        return new UiInteraction(id, pointerHovered, pressed, held, released, clicked, focused);
    }

    /**
     * Dibuja un botón y devuelve si se activó con ratón o teclado.
     *
     * @param id    identidad estable
     * @param rect  área del botón
     * @param label etiqueta
     * @return {@code true} si se pulsó
     */
    public boolean button(UiId id, UiRect rect, String label) {
        return button(id, rect, label, style, true);
    }

    /**
     * Dibuja un botón con estilo y estado indicados.
     *
     * @param id      identidad estable
     * @param rect    área del botón
     * @param label   etiqueta
     * @param style   estilo
     * @param enabled si acepta entrada
     * @return {@code true} si se pulsó
     */
    public boolean button(UiId id, UiRect rect, String label, UiStyle style, boolean enabled) {
        Objects.requireNonNull(rect, "rect");
        Objects.requireNonNull(style, "style");
        if (rect.width() <= 0 || rect.height() <= 0) {
            return false;
        }
        UiInteraction hit = interact(id, rect, enabled);
        Vec4 background = !enabled ? style.background()
                : hit.pressed() ? style.backgroundPressed()
                : hit.hovered() ? style.backgroundHover()
                : style.background();
        rect(rect, background);
        if (style.borderWidth() > 0) {
            border(rect, hit.focused() ? style.borderFocused() : style.border(), style.borderWidth());
        }
        textCentered(label, rect, style.textScale(),
                enabled ? style.text() : style.textDisabled());
        return hit.clicked();
    }

    /**
     * Dibuja un interruptor y devuelve el valor nuevo.
     *
     * @param id    identidad estable
     * @param rect  área
     * @param label etiqueta
     * @param value valor actual
     * @return el valor nuevo
     */
    public boolean toggle(UiId id, UiRect rect, String label, boolean value) {
        boolean clicked = button(id, rect, (value ? "ON  " : "OFF ") + label);
        return clicked ? !value : value;
    }

    /**
     * Dibuja un slider horizontal y devuelve el valor nuevo.
     *
     * <p>Se puede arrastrar con el ratón y ajustar con las flechas cuando tiene
     * el foco.
     *
     * @param id    identidad estable
     * @param rect  área
     * @param value valor actual
     * @param min   mínimo
     * @param max   máximo
     * @return el valor nuevo
     */
    public float slider(UiId id, UiRect rect, float value, float min, float max) {
        Objects.requireNonNull(rect, "rect");
        if (!Float.isFinite(min) || !Float.isFinite(max) || !(min < max)) {
            throw new IllegalArgumentException("Rango de slider inválido: " + min + ".." + max);
        }
        if (!Float.isFinite(value)) {
            throw new IllegalArgumentException("El valor del slider debe ser finito: " + value);
        }
        float clamped = Math.max(min, Math.min(max, value));
        if (rect.width() <= 0 || rect.height() <= 0) {
            return clamped;
        }
        UiInteraction hit = interact(id, rect);

        if (hit.focused()) {
            float step = (max - min) / 20f;
            if (input.leftPressed() || input.downPressed()) {
                clamped -= step;
            }
            if (input.rightPressed() || input.upPressed()) {
                clamped += step;
            }
        }
        if ((hit.pressed() || hit.held()) && !input.cursorCaptured() && rect.width() > 0) {
            float t = (input.mouseX() - rect.x()) / rect.width();
            clamped = min + Math.max(0, Math.min(1, t)) * (max - min);
        }
        clamped = Math.max(min, Math.min(max, clamped));

        float trackHeight = Math.max(4, rect.height() * 0.18f);
        float trackY = rect.centerY() - trackHeight * 0.5f;
        float t = (clamped - min) / (max - min);
        rect(rect.x(), trackY, rect.width(), trackHeight, style.border());
        float fillWidth = rect.width() * t;
        if (fillWidth > 0) {
            rect(rect.x(), trackY, fillWidth, trackHeight, style.borderFocused());
        }

        float knob = Math.max(8, rect.height() * 0.7f);
        float knobX = rect.x() + rect.width() * t - knob * 0.5f;
        float knobY = rect.centerY() - knob * 0.5f;
        UiRect knobRect = new UiRect(knobX, knobY, knob, knob);
        rect(knobRect, hit.hovered() || hit.active() ? style.backgroundHover() : style.background());
        if (style.borderWidth() > 0) {
            border(knobRect, hit.focused() ? style.borderFocused() : style.border(), style.borderWidth());
        }
        return clamped;
    }

    /**
     * Dibuja una barra de progreso no interactiva.
     *
     * @param rect  área
     * @param value valor actual
     * @param min   mínimo
     * @param max   máximo
     */
    public void progressBar(UiRect rect, float value, float min, float max) {
        Objects.requireNonNull(rect, "rect");
        if (!Float.isFinite(min) || !Float.isFinite(max) || !(min < max)) {
            throw new IllegalArgumentException("Rango de barra inválido: " + min + ".." + max);
        }
        if (!Float.isFinite(value)) {
            throw new IllegalArgumentException("El valor de la barra debe ser finito: " + value);
        }
        if (rect.width() <= 0 || rect.height() <= 0) {
            return;
        }
        float t = Math.max(0, Math.min(1, (value - min) / (max - min)));
        rect(rect, style.background());
        float fillWidth = rect.width() * t;
        if (fillWidth > 0) {
            rect(rect.x(), rect.y(), fillWidth, rect.height(), style.borderFocused());
        }
        if (style.borderWidth() > 0) {
            border(rect, style.border(), style.borderWidth());
        }
    }

    /**
     * Dibuja un panel con el estilo indicado.
     *
     * @param rect  área
     * @param style estilo
     */
    public void panel(UiRect rect, UiStyle style) {
        Objects.requireNonNull(rect, "rect");
        Objects.requireNonNull(style, "style");
        if (rect.width() <= 0 || rect.height() <= 0) {
            return;
        }
        rect(rect, style.background());
        if (style.borderWidth() > 0) {
            border(rect, style.border(), style.borderWidth());
        }
    }

    /** @return {@code true} si no hay ninguna orden */
    public boolean isEmpty() {
        for (List<Command> commands : layers.values()) {
            if (!commands.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** @return número total de órdenes acumuladas */
    public int commandCount() {
        int count = 0;
        for (List<Command> commands : layers.values()) {
            count += commands.size();
        }
        return count;
    }

    List<Command> commands(UiLayer target) {
        return layers.get(target);
    }

    private void add(Command command) {
        layers.get(layer).add(command);
    }

    private void moveFocus(int delta) {
        if (previousFocusOrder.isEmpty()) {
            return;
        }
        int index = focusedId == null ? -1 : previousFocusOrder.indexOf(focusedId);
        if (index < 0) {
            index = delta > 0 ? -1 : 0;
        }
        int next = Math.floorMod(index + delta, previousFocusOrder.size());
        focusedId = previousFocusOrder.get(next);
        wantsKeyboard = true;
    }

    sealed interface Command permits Text, Rect, Image {
    }

    record Text(String text, Anchor anchor, float offsetX, float offsetY,
                float scale, Vec4 color) implements Command {

        Text {
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(anchor, "anchor");
            Objects.requireNonNull(color, "color");
            requireFinite(offsetX, "offsetX");
            requireFinite(offsetY, "offsetY");
            if (!(scale > 0) || !Float.isFinite(scale)) {
                throw new IllegalArgumentException("La escala debe ser finita y mayor que cero: " + scale);
            }
            requireColor(color, "color");
        }
    }

    record Rect(Anchor anchor, float offsetX, float offsetY,
                float width, float height, Vec4 color) implements Command {

        Rect {
            Objects.requireNonNull(anchor, "anchor");
            Objects.requireNonNull(color, "color");
            requireSize(width, height);
            requireFinite(offsetX, "offsetX");
            requireFinite(offsetY, "offsetY");
            requireColor(color, "color");
        }
    }

    record Image(TextureData texture, Anchor anchor, float offsetX, float offsetY,
                 float width, float height, Vec4 tint) implements Command {

        Image {
            Objects.requireNonNull(texture, "texture");
            Objects.requireNonNull(anchor, "anchor");
            Objects.requireNonNull(tint, "tint");
            requireSize(width, height);
            requireFinite(offsetX, "offsetX");
            requireFinite(offsetY, "offsetY");
            requireColor(tint, "tint");
        }
    }

    private static void requireSize(float width, float height) {
        if (!(width > 0) || !Float.isFinite(width)) {
            throw new IllegalArgumentException("El ancho debe ser finito y mayor que cero: " + width);
        }
        if (!(height > 0) || !Float.isFinite(height)) {
            throw new IllegalArgumentException("El alto debe ser finito y mayor que cero: " + height);
        }
    }

    private static void requireFinite(float value, String name) {
        if (!Float.isFinite(value)) {
            throw new IllegalArgumentException(name + " debe ser finito: " + value);
        }
    }

    private static void requireColor(Vec4 color, String name) {
        if (color.x() < 0 || color.y() < 0 || color.z() < 0 || color.w() < 0
                || color.x() > 1 || color.y() > 1 || color.z() > 1 || color.w() > 1) {
            throw new IllegalArgumentException(name + " debe estar en [0, 1]: " + color);
        }
    }
}
