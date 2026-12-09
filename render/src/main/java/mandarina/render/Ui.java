package mandarina.render;

import mandarina.math.Vec4;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * UI inmediata en espacio de pantalla: texto, rectángulos e imágenes.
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
 * <p>El texto usa la fuente bitmap 5x7 incluida; se convierte a mayúsculas.
 * Las órdenes se agrupan por {@link UiLayer} y se dibujan en orden de enum.
 */
public final class Ui {

    private final Map<UiLayer, List<Command>> layers = new EnumMap<>(UiLayer.class);

    private UiLayer layer = UiLayer.DEFAULT;

    /** Crea una UI vacía. */
    public Ui() {
        for (UiLayer value : UiLayer.values()) {
            layers.put(value, new ArrayList<>());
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
