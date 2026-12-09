package mandarina.render;

import mandarina.math.Vec3;

import java.util.Objects;

/**
 * Quad texturizado en el mundo, orientado según un {@link BillboardMode}.
 *
 * <p>La entidad necesita un componente espacial (`MatrixTransform` o
 * `Transform`) que aporte la posición. En modos de billboard se ignora la
 * rotación de esa transformación; en {@link BillboardMode#FIXED} se usa la
 * matriz completa.
 *
 * <p>El tamaño está en unidades de mundo y se centra en la posición de la
 * entidad. La textura puede compartirse entre muchas entidades. Para animar
 * fotogramas, combínalo con {@link SpriteAnimation}.
 *
 * @param texture textura difusa; su canal alfa se respeta
 * @param width   ancho en unidades de mundo
 * @param height  alto en unidades de mundo
 * @param tint    color multiplicativo, canales en {@code [0, 1]}
 * @param layer   capa de dibujo; las capas mayores se dibujan encima
 * @param mode    orientación del quad
 */
public record Sprite(TextureData texture, float width, float height, Vec3 tint, int layer, BillboardMode mode) {

    public Sprite {
        Objects.requireNonNull(texture, "texture");
        Objects.requireNonNull(tint, "tint");
        Objects.requireNonNull(mode, "mode");
        if (!(width > 0) || !Float.isFinite(width)) {
            throw new IllegalArgumentException("El ancho debe ser finito y mayor que cero: " + width);
        }
        if (!(height > 0) || !Float.isFinite(height)) {
            throw new IllegalArgumentException("El alto debe ser finito y mayor que cero: " + height);
        }
        if (tint.x() < 0 || tint.y() < 0 || tint.z() < 0
                || tint.x() > 1 || tint.y() > 1 || tint.z() > 1) {
            throw new IllegalArgumentException("El tinte debe estar en [0, 1]: " + tint);
        }
    }

    /**
     * Sprite centrado, blanco, capa 0 y orientado a la cámara.
     *
     * @param texture textura difusa
     * @param width   ancho en unidades de mundo
     * @param height  alto en unidades de mundo
     */
    public Sprite(TextureData texture, float width, float height) {
        this(texture, width, height, Vec3.ONE, 0, BillboardMode.FACING_CAMERA);
    }

    /**
     * @param texture nueva textura
     * @return una copia con esa textura
     */
    public Sprite withTexture(TextureData texture) {
        return new Sprite(texture, width, height, tint, layer, mode);
    }

    /**
     * @param tint nuevo tinte
     * @return una copia con ese tinte
     */
    public Sprite withTint(Vec3 tint) {
        return new Sprite(texture, width, height, tint, layer, mode);
    }

    /**
     * @param layer nueva capa
     * @return una copia en esa capa
     */
    public Sprite withLayer(int layer) {
        return new Sprite(texture, width, height, tint, layer, mode);
    }

    /**
     * @param mode nueva orientación
     * @return una copia con ese modo
     */
    public Sprite withMode(BillboardMode mode) {
        return new Sprite(texture, width, height, tint, layer, mode);
    }
}
