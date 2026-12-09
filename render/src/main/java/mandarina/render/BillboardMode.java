package mandarina.render;

/**
 * Cómo orienta un {@link Sprite} su quad respecto de la cámara.
 */
public enum BillboardMode {

    /** El quad mira siempre a la cámara y se inclina con ella. */
    FACING_CAMERA,

    /** El quad gira solo sobre el eje Y y permanece vertical. */
    CYLINDRICAL,

    /** El quad usa la rotación y escala de la transformación de la entidad. */
    FIXED
}
