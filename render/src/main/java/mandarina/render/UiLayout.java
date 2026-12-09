package mandarina.render;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Árbol de geometría para UI automática.
 *
 * <p>El consumidor declara paneles anclados a la ventana y, dentro, columnas,
 * filas y slots. {@link UiLayoutModule} recorre el árbol cada frame y escribe
 * {@link UiRect} en cada nodo. La UI sigue siendo inmediata: el consumidor
 * dibuja e interactúa con {@link #rect(String)}.
 *
 * <p>El árbol es retenido. Si cambia la pantalla, se llama a {@link #clear()} y
 * se vuelve a construir antes de que el módulo de layout calcule. Para menús
 * estables también se puede construir una sola vez.
 *
 * <p>Este ejemplo declara un menú centrado con tres botones:
 * <pre>{@code
 * layout.clear();
 * layout.panel("menu", Anchor.CENTER, 420, 280, UiInsets.all(24)).column("menu.column", 12)
 *         .slot("menu.play", 44)
 *         .slot("menu.options", 44)
 *         .slot("menu.quit", 44);
 * }</pre>
 *
 * <p>Después de {@link #compute(float, float)} se consulta
 * {@code layout.rect("menu.play")}.
 */
public final class UiLayout {

    private final Map<String, Node> nodes = new LinkedHashMap<>();
    private final List<Node> roots = new ArrayList<>();
    private float viewportWidth;
    private float viewportHeight;

    /** Crea un layout vacío. */
    public UiLayout() {
    }

    /** Borra todos los paneles y nodos. */
    public void clear() {
        nodes.clear();
        roots.clear();
    }

    /** @return {@code true} si no hay ningún panel raíz */
    public boolean isEmpty() {
        return roots.isEmpty();
    }

    /** @return el tamaño de la ventana usado en el último cálculo */
    public UiRect viewport() {
        return new UiRect(0, 0, viewportWidth, viewportHeight);
    }

    /**
     * @param id identificador estable
     * @return el rectángulo calculado
     * @throws IllegalArgumentException si el id no existe o no se ha calculado
     */
    public UiRect rect(String id) {
        Objects.requireNonNull(id, "id");
        Node node = nodes.get(id);
        if (node == null) {
            throw new IllegalArgumentException("No hay ningún nodo de layout con id '" + id + "'");
        }
        if (node.rect == null) {
            throw new IllegalArgumentException("El nodo de layout '" + id
                    + "' todavía no tiene rect; llama antes a compute(...)");
        }
        return node.rect;
    }

    /**
     * @param id identificador estable
     * @return el rectángulo si existe y ya se calculó
     */
    public Optional<UiRect> find(String id) {
        Node node = nodes.get(Objects.requireNonNull(id, "id"));
        return Optional.ofNullable(node == null ? null : node.rect);
    }

    /**
     * Añade un panel raíz.
     *
     * @param id     identificador del panel
     * @param anchor ancla dentro de la ventana
     * @param width  ancho en píxeles
     * @param height alto en píxeles
     * @return constructor del contenido
     */
    public Panel panel(String id, Anchor anchor, float width, float height) {
        return panel(id, anchor, UiSize.fixed(width), UiSize.fixed(height), UiInsets.NONE, 0, 0);
    }

    /**
     * Añade un panel raíz.
     *
     * @param id      identificador del panel
     * @param anchor  ancla dentro de la ventana
     * @param width   ancho en píxeles
     * @param height  alto en píxeles
     * @param padding margen interior
     * @return constructor del contenido
     */
    public Panel panel(String id, Anchor anchor, float width, float height, UiInsets padding) {
        return panel(id, anchor, UiSize.fixed(width), UiSize.fixed(height), padding, 0, 0);
    }

    /**
     * Añade un panel raíz con desplazamiento respecto al ancla.
     *
     * @param id      identificador del panel
     * @param anchor  ancla dentro de la ventana
     * @param width   ancho en píxeles
     * @param height  alto en píxeles
     * @param padding margen interior
     * @param offsetX desplazamiento respecto al ancla
     * @param offsetY desplazamiento respecto al ancla
     * @return constructor del contenido
     */
    public Panel panel(String id, Anchor anchor, float width, float height,
                       UiInsets padding, float offsetX, float offsetY) {
        return panel(id, anchor, UiSize.fixed(width), UiSize.fixed(height),
                padding, offsetX, offsetY);
    }

    /**
     * Añade un panel raíz.
     *
     * @param id     identificador del panel
     * @param anchor ancla dentro de la ventana
     * @param width  ancho
     * @param height alto
     * @return constructor del contenido
     */
    public Panel panel(String id, Anchor anchor, UiSize width, UiSize height) {
        return panel(id, anchor, width, height, UiInsets.NONE, 0, 0);
    }

    /**
     * Añade un panel raíz con desplazamiento respecto al ancla.
     *
     * @param id      identificador del panel
     * @param anchor  ancla dentro de la ventana
     * @param width   ancho
     * @param height  alto
     * @param padding margen interior
     * @param offsetX desplazamiento respecto al ancla
     * @param offsetY desplazamiento respecto al ancla
     * @return constructor del contenido
     */
    public Panel panel(String id, Anchor anchor, UiSize width, UiSize height,
                       UiInsets padding, float offsetX, float offsetY) {
        Node node = newNode(id, Kind.PANEL);
        node.anchor = Objects.requireNonNull(anchor, "anchor");
        node.widthSpec = Objects.requireNonNull(width, "width");
        node.heightSpec = Objects.requireNonNull(height, "height");
        node.padding = Objects.requireNonNull(padding, "padding");
        if (!Float.isFinite(offsetX) || !Float.isFinite(offsetY)) {
            throw new IllegalArgumentException("El offset debe ser finito: "
                    + offsetX + ", " + offsetY);
        }
        node.offsetX = offsetX;
        node.offsetY = offsetY;
        roots.add(node);
        return new Panel(node);
    }

    /**
     * Calcula posiciones y tamaños de todo el árbol.
     *
     * @param viewportWidth  ancho de la ventana
     * @param viewportHeight alto de la ventana
     */
    public void compute(float viewportWidth, float viewportHeight) {
        if (!Float.isFinite(viewportWidth) || viewportWidth < 0
                || !Float.isFinite(viewportHeight) || viewportHeight < 0) {
            throw new IllegalArgumentException("El viewport debe ser finito y no negativo: "
                    + viewportWidth + "x" + viewportHeight);
        }
        this.viewportWidth = viewportWidth;
        this.viewportHeight = viewportHeight;
        for (Node root : roots) {
            float width = resolveRoot(root.widthSpec, viewportWidth);
            float height = resolveRoot(root.heightSpec, viewportHeight);
            float x = AnchorMath.originX(root.anchor, viewportWidth, width, root.offsetX);
            float y = AnchorMath.originY(root.anchor, viewportHeight, height, root.offsetY);
            layoutNode(root, new UiRect(x, y, width, height));
        }
    }

    private void layoutNode(Node node, UiRect rect) {
        node.rect = rect;
        if (node.kind == Kind.LEAF) {
            return;
        }
        UiRect content = rect.inset(node.padding);
        if (node.kind == Kind.PANEL) {
            if (node.child != null) {
                layoutNode(node.child, content);
            }
            return;
        }
        layoutChildren(node, content, node.kind == Kind.COLUMN);
    }

    private void layoutChildren(Node parent, UiRect content, boolean vertical) {
        int count = parent.children.size();
        if (count == 0) {
            return;
        }
        float mainArea = vertical ? content.height() : content.width();
        float mainAvailable = Math.max(0, mainArea - parent.gap * (count - 1));

        float fixedTotal = 0;
        float percentTotal = 0;
        int fillCount = 0;
        for (Node child : parent.children) {
            UiSize spec = vertical ? child.heightSpec : child.widthSpec;
            if (spec instanceof UiSize.Fixed fixed) {
                fixedTotal += fixed.pixels();
            } else if (spec instanceof UiSize.Percent percent) {
                percentTotal += percent.fraction() * mainAvailable;
            } else {
                fillCount++;
            }
        }
        float remaining = Math.max(0, mainAvailable - fixedTotal - percentTotal);
        float fillShare = fillCount == 0 ? 0 : remaining / fillCount;

        float cursor = vertical ? content.y() : content.x();
        for (Node child : parent.children) {
            UiSize mainSpec = vertical ? child.heightSpec : child.widthSpec;
            float main = switch (mainSpec) {
                case UiSize.Fixed fixed -> fixed.pixels();
                case UiSize.Percent percent -> percent.fraction() * mainAvailable;
                case UiSize.Fill fill -> fillShare;
            };
            UiSize crossSpec = vertical ? child.widthSpec : child.heightSpec;
            float crossAvailable = vertical ? content.width() : content.height();
            float cross = resolveCross(crossSpec, crossAvailable);

            UiRect childRect;
            if (vertical) {
                float x = switch (parent.align) {
                    case START, STRETCH -> content.x();
                    case CENTER -> content.x() + (content.width() - cross) * 0.5f;
                    case END -> content.right() - cross;
                };
                childRect = new UiRect(x, cursor, cross, main);
            } else {
                float y = switch (parent.align) {
                    case START, STRETCH -> content.y();
                    case CENTER -> content.y() + (content.height() - cross) * 0.5f;
                    case END -> content.bottom() - cross;
                };
                childRect = new UiRect(cursor, y, main, cross);
            }
            layoutNode(child, childRect);
            cursor += main + parent.gap;
        }
    }

    private static float resolveRoot(UiSize spec, float available) {
        return switch (spec) {
            case UiSize.Fixed fixed -> fixed.pixels();
            case UiSize.Percent percent -> percent.fraction() * available;
            case UiSize.Fill fill -> available;
        };
    }

    private static float resolveCross(UiSize spec, float available) {
        return switch (spec) {
            case UiSize.Fixed fixed -> Math.min(fixed.pixels(), available);
            case UiSize.Percent percent -> percent.fraction() * available;
            case UiSize.Fill fill -> available;
        };
    }

    private Node newNode(String id, Kind kind) {
        String checked = requireId(id);
        Node node = new Node(checked, kind);
        if (nodes.putIfAbsent(checked, node) != null) {
            throw new IllegalArgumentException("Id de layout duplicado: '" + checked + "'");
        }
        return node;
    }

    private static void addSpace(Node parent, float amount, boolean vertical) {
        if (!Float.isFinite(amount) || amount < 0) {
            throw new IllegalArgumentException("El espacio debe ser finito y no negativo: " + amount);
        }
        Node node = new Node(null, Kind.LEAF);
        if (vertical) {
            node.heightSpec = UiSize.fixed(amount);
            node.widthSpec = UiSize.fill();
        } else {
            node.widthSpec = UiSize.fixed(amount);
            node.heightSpec = UiSize.fill();
        }
        parent.children.add(node);
    }

    private void setPanelChild(Node panel, Node child) {
        if (panel.child != null) {
            throw new IllegalStateException("El panel ya tiene contenido");
        }
        panel.child = child;
    }

    private static void requireGap(float gap) {
        if (!Float.isFinite(gap) || gap < 0) {
            throw new IllegalArgumentException("El gap debe ser finito y no negativo: " + gap);
        }
    }

    private static String requireId(String id) {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("El id de layout no puede estar vacío");
        }
        return id;
    }

    private enum Kind {
        PANEL, COLUMN, ROW, LEAF
    }

    private static final class Node {

        private final String id;
        private final Kind kind;
        private final List<Node> children = new ArrayList<>();
        private UiSize widthSpec = UiSize.fill();
        private UiSize heightSpec = UiSize.fill();
        private UiInsets padding = UiInsets.NONE;
        private UiAlign align = UiAlign.STRETCH;
        private Anchor anchor = Anchor.TOP_LEFT;
        private float offsetX;
        private float offsetY;
        private float gap;
        private Node child;
        private UiRect rect;

        private Node(String id, Kind kind) {
            this.id = id;
            this.kind = kind;
        }

        private UiRect requireRect() {
            if (rect == null) {
                throw new IllegalStateException("El nodo '" + id + "' todavía no tiene rect");
            }
            return rect;
        }
    }

    /** Constructor del contenido de un panel. */
    public final class Panel {

        private final Node node;

        private Panel(Node node) {
            this.node = node;
        }

        /**
         * @param padding margen interior
         * @return este panel
         */
        public Panel padding(UiInsets padding) {
            node.padding = Objects.requireNonNull(padding, "padding");
            return this;
        }

        /** @return rectángulo calculado del panel */
        public UiRect rect() {
            return node.requireRect();
        }

        /**
         * Coloca una columna que ocupa todo el contenido del panel.
         *
         * @param id  identificador de la columna
         * @param gap separación entre hijos
         * @return constructor de la columna
         */
        public Column column(String id, float gap) {
            Node column = newNode(id, Kind.COLUMN);
            column.heightSpec = UiSize.fill();
            column.widthSpec = UiSize.fill();
            column.gap = gap;
            requireGap(gap);
            setPanelChild(node, column);
            return new Column(column);
        }

        /**
         * Coloca una fila que ocupa todo el contenido del panel.
         *
         * @param id  identificador de la fila
         * @param gap separación entre hijos
         * @return constructor de la fila
         */
        public Row row(String id, float gap) {
            Node row = newNode(id, Kind.ROW);
            row.heightSpec = UiSize.fill();
            row.widthSpec = UiSize.fill();
            row.gap = gap;
            requireGap(gap);
            setPanelChild(node, row);
            return new Row(row);
        }

        /**
         * Coloca un slot único que ocupa todo el contenido del panel.
         *
         * @param id identificador del slot
         * @return este panel
         */
        public Panel slot(String id) {
            Node leaf = newNode(id, Kind.LEAF);
            leaf.widthSpec = UiSize.fill();
            leaf.heightSpec = UiSize.fill();
            setPanelChild(node, leaf);
            return this;
        }
    }

    /** Constructor de una columna. */
    public final class Column {

        private final Node node;

        private Column(Node node) {
            this.node = node;
        }

        public Column gap(float gap) {
            requireGap(gap);
            node.gap = gap;
            return this;
        }

        public Column align(UiAlign align) {
            node.align = Objects.requireNonNull(align, "align");
            return this;
        }

        public Column padding(UiInsets padding) {
            node.padding = Objects.requireNonNull(padding, "padding");
            return this;
        }

        /** @return rectángulo calculado */
        public UiRect rect() {
            return node.requireRect();
        }

        /** Añade un slot de altura fija que ocupa el ancho disponible. */
        public Column slot(String id, float height) {
            return slot(id, UiSize.fixed(height), UiSize.fill());
        }

        /** Añade un slot con altura indicada. */
        public Column slot(String id, UiSize height) {
            return slot(id, height, UiSize.fill());
        }

        /** Añade un slot con altura y ancho indicados. */
        public Column slot(String id, UiSize height, UiSize width) {
            Node leaf = newNode(id, Kind.LEAF);
            leaf.heightSpec = Objects.requireNonNull(height, "height");
            leaf.widthSpec = Objects.requireNonNull(width, "width");
            node.children.add(leaf);
            return this;
        }

        /** Añade un espacio vertical. */
        public Column space(float height) {
            addSpace(node, height, true);
            return this;
        }

        /** Añade una columna que ocupa el espacio restante. */
        public Column column(String id, float gap) {
            return column(id, UiSize.fill(), gap);
        }

        /** Añade una columna de altura indicada. */
        public Column column(String id, UiSize height, float gap) {
            Node child = newNode(id, Kind.COLUMN);
            child.heightSpec = Objects.requireNonNull(height, "height");
            child.widthSpec = UiSize.fill();
            child.gap = gap;
            requireGap(gap);
            node.children.add(child);
            return new Column(child);
        }

        /** Añade una fila que ocupa el ancho disponible. */
        public Row row(String id, float gap) {
            return row(id, UiSize.fill(), gap);
        }

        /** Añade una fila de altura indicada. */
        public Row row(String id, UiSize height, float gap) {
            Node child = newNode(id, Kind.ROW);
            child.heightSpec = Objects.requireNonNull(height, "height");
            child.widthSpec = UiSize.fill();
            child.gap = gap;
            requireGap(gap);
            node.children.add(child);
            return new Row(child);
        }
    }

    /** Constructor de una fila. */
    public final class Row {

        private final Node node;

        private Row(Node node) {
            this.node = node;
        }

        public Row gap(float gap) {
            requireGap(gap);
            node.gap = gap;
            return this;
        }

        public Row align(UiAlign align) {
            node.align = Objects.requireNonNull(align, "align");
            return this;
        }

        public Row padding(UiInsets padding) {
            node.padding = Objects.requireNonNull(padding, "padding");
            return this;
        }

        /** @return rectángulo calculado */
        public UiRect rect() {
            return node.requireRect();
        }

        /** Añade un slot de ancho fijo que ocupa el alto disponible. */
        public Row slot(String id, float width) {
            return slot(id, UiSize.fixed(width), UiSize.fill());
        }

        /** Añade un slot con ancho indicado. */
        public Row slot(String id, UiSize width) {
            return slot(id, width, UiSize.fill());
        }

        /** Añade un slot con ancho y alto indicados. */
        public Row slot(String id, UiSize width, UiSize height) {
            Node leaf = newNode(id, Kind.LEAF);
            leaf.widthSpec = Objects.requireNonNull(width, "width");
            leaf.heightSpec = Objects.requireNonNull(height, "height");
            node.children.add(leaf);
            return this;
        }

        /** Añade un espacio horizontal. */
        public Row space(float width) {
            addSpace(node, width, false);
            return this;
        }

        /** Añade una fila que ocupa el espacio restante. */
        public Row row(String id, float gap) {
            return row(id, UiSize.fill(), gap);
        }

        /** Añade una fila de ancho indicado. */
        public Row row(String id, UiSize width, float gap) {
            Node child = newNode(id, Kind.ROW);
            child.widthSpec = Objects.requireNonNull(width, "width");
            child.heightSpec = UiSize.fill();
            child.gap = gap;
            requireGap(gap);
            node.children.add(child);
            return new Row(child);
        }

        /** Añade una columna que ocupa el alto disponible. */
        public Column column(String id, float gap) {
            return column(id, UiSize.fill(), gap);
        }

        /** Añade una columna de ancho indicado. */
        public Column column(String id, UiSize width, float gap) {
            Node child = newNode(id, Kind.COLUMN);
            child.widthSpec = Objects.requireNonNull(width, "width");
            child.heightSpec = UiSize.fill();
            child.gap = gap;
            requireGap(gap);
            node.children.add(child);
            return new Column(child);
        }
    }
}
