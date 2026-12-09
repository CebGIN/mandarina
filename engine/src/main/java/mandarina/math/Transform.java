package mandarina.math;

import java.util.Objects;

/**
 * Transformación afín de una entidad, en ángulos de Euler (radianes).
 *
 * <p>El orden es escala, rotación Z, rotación X, rotación Y y traslación:
 * {@code T * Ry * Rx * Rz * S}. Es suficiente para la demo y fácil de razonar;
 * si algún día hacen falta rotaciones compuestas serias, el siguiente paso es
 * un cuaternión, no más ángulos de Euler.
 */
public final class Transform {

    /** Posición en el espacio del mundo. */
    public Vec3 position;
    /** Rotación Euler en radianes, aplicada X, luego Y, luego Z. */
    public Vec3 rotation;
    /** Escala por eje. */
    public Vec3 scale;

    /** Crea una transformación en el origen, sin rotación y escala 1. */
    public Transform() {
        this(Vec3.ZERO, Vec3.ZERO, Vec3.ONE);
    }

    /** Crea una transformación en la posición dada, sin rotación y escala 1.
     *
     * @param position posición inicial
     */
    public Transform(Vec3 position) {
        this(position, Vec3.ZERO, Vec3.ONE);
    }

    /** Crea una transformación completa.
     *
     * @param position posición
     * @param rotation rotación Euler en radianes
     * @param scale    escala por eje
     */
    public Transform(Vec3 position, Vec3 rotation, Vec3 scale) {
        this.position = position;
        this.rotation = rotation;
        this.scale = scale;
    }

    /** Compone la transformación en una matriz.
     *
     * @return {@code T * Ry * Rx * Rz * S}
     */
    public Mat4 toMatrix() {
        return Mat4.translation(position)
                .multiply(Mat4.rotationY(rotation.y()))
                .multiply(Mat4.rotationX(rotation.x()))
                .multiply(Mat4.rotationZ(rotation.z()))
                .multiply(Mat4.scale(scale));
    }

    /** Copia independiente de esta transformación.
     *
     * @return una transformación nueva con los mismos valores
     */
    public Transform copy() {
        return new Transform(position, rotation, scale);
    }

    /**
     * Interpola linealmente dos transformaciones. La rotación se interpola
     * componente a componente en Euler; para giros que cruzan {@code ±PI} puede
     * girar por el camino largo. Es suficiente para interpolación de render a
     * paso fijo y evita introducir cuaterniones en esta versión.
     *
     * @param from transformación de origen
     * @param to   transformación de destino
     * @param t    factor en {@code [0, 1]}; fuera de rango se recorta
     * @return una transformación nueva interpolada
     */
    public static Transform lerp(Transform from, Transform to, float t) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (!Float.isFinite(t)) {
            throw new IllegalArgumentException("t debe ser finito: " + t);
        }
        float amount = Math.max(0f, Math.min(1f, t));
        return new Transform(
                from.position.lerp(to.position, amount),
                from.rotation.lerp(to.rotation, amount),
                from.scale.lerp(to.scale, amount)
        );
    }
}
