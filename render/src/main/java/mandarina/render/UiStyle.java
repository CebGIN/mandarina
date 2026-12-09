package mandarina.render;

import mandarina.math.Vec4;

import java.util.Objects;

/**
 * Colores y medidas de los widgets de UI.
 *
 * <p>Los colores son RGBA en {@code [0, 1]}. El estilo es inmutable; para uno
 * propio, construye el record con los colores que necesites.
 *
 * @param background       fondo normal
 * @param backgroundHover  fondo con el cursor encima
 * @param backgroundPressed fondo pulsado o arrastrado
 * @param border           borde normal
 * @param borderFocused    borde con foco de teclado
 * @param text             texto normal
 * @param textDisabled     texto deshabilitado
 * @param borderWidth      grosor del borde en píxeles
 * @param textScale        escala de la fuente para etiquetas
 */
public record UiStyle(Vec4 background, Vec4 backgroundHover, Vec4 backgroundPressed,
                      Vec4 border, Vec4 borderFocused,
                      Vec4 text, Vec4 textDisabled,
                      float borderWidth, float textScale) {

    public UiStyle {
        Objects.requireNonNull(background, "background");
        Objects.requireNonNull(backgroundHover, "backgroundHover");
        Objects.requireNonNull(backgroundPressed, "backgroundPressed");
        Objects.requireNonNull(border, "border");
        Objects.requireNonNull(borderFocused, "borderFocused");
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(textDisabled, "textDisabled");
        requireColor(background, "background");
        requireColor(backgroundHover, "backgroundHover");
        requireColor(backgroundPressed, "backgroundPressed");
        requireColor(border, "border");
        requireColor(borderFocused, "borderFocused");
        requireColor(text, "text");
        requireColor(textDisabled, "textDisabled");
        if (!Float.isFinite(borderWidth) || borderWidth < 0) {
            throw new IllegalArgumentException("El grosor del borde debe ser finito y no negativo: "
                    + borderWidth);
        }
        if (!Float.isFinite(textScale) || textScale <= 0) {
            throw new IllegalArgumentException("La escala de texto debe ser finita y positiva: "
                    + textScale);
        }
    }

    /** @return un estilo oscuro con acento ámbar */
    public static UiStyle defaults() {
        return new UiStyle(
                new Vec4(0.10f, 0.13f, 0.20f, 0.94f),
                new Vec4(0.16f, 0.21f, 0.31f, 0.97f),
                new Vec4(0.23f, 0.31f, 0.46f, 1f),
                new Vec4(0.34f, 0.41f, 0.55f, 1f),
                new Vec4(1.0f, 0.72f, 0.30f, 1f),
                new Vec4(0.94f, 0.96f, 0.99f, 1f),
                new Vec4(0.55f, 0.58f, 0.64f, 1f),
                2f,
                1.8f
        );
    }

    private static void requireColor(Vec4 color, String name) {
        if (color.x() < 0 || color.y() < 0 || color.z() < 0 || color.w() < 0
                || color.x() > 1 || color.y() > 1 || color.z() > 1 || color.w() > 1) {
            throw new IllegalArgumentException(name + " debe estar en [0, 1]: " + color);
        }
    }
}
