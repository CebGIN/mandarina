package mandarina.render;

/**
 * Tamaño de un nodo de layout a lo largo de un eje.
 *
 * <p>{@code fill} reparte el espacio que sobra; {@code percent} toma una
 * fracción del espacio disponible y {@code fixed} usa píxeles.
 */
public sealed interface UiSize permits UiSize.Fixed, UiSize.Percent, UiSize.Fill {

    /** @return tamaño fijo en píxeles */
    static UiSize fixed(float pixels) {
        return new Fixed(pixels);
    }

    /** @return fracción del espacio disponible, en {@code [0, 1]} */
    static UiSize percent(float fraction) {
        return new Percent(fraction);
    }

    /** @return ocupa todo el espacio disponible o reparte el sobrante */
    static UiSize fill() {
        return new Fill();
    }

    /** Tamaño fijo. */
    record Fixed(float pixels) implements UiSize {
        public Fixed {
            requireFinite(pixels);
            if (pixels < 0) {
                throw new IllegalArgumentException("El tamaño fijo no puede ser negativo: " + pixels);
            }
        }
    }

    /** Porcentaje del espacio disponible. */
    record Percent(float fraction) implements UiSize {
        public Percent {
            requireFinite(fraction);
            if (fraction < 0 || fraction > 1) {
                throw new IllegalArgumentException("El porcentaje debe estar en [0, 1]: " + fraction);
            }
        }
    }

    /** Ocupa el espacio restante. */
    record Fill() implements UiSize {
    }

    private static void requireFinite(float value) {
        if (!Float.isFinite(value)) {
            throw new IllegalArgumentException("El tamaño debe ser finito: " + value);
        }
    }
}
