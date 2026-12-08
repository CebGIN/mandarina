package mandarina.math;

/** Vector 4D inmutable, útil para transformar puntos con matrices.
 *
 * @param x componente X
 * @param y componente Y
 * @param z componente Z
 * @param w componente homogénea
 */
public record Vec4(float x, float y, float z, float w) {

    public static final Vec4 ZERO = new Vec4(0, 0, 0, 0);

    public Vec3 xyz() {
        return new Vec3(x, y, z);
    }

    public Vec4 add(Vec4 other) {
        return new Vec4(x + other.x, y + other.y, z + other.z, w + other.w);
    }

    public Vec4 scale(float scalar) {
        return new Vec4(x * scalar, y * scalar, z * scalar, w * scalar);
    }

    public float dot(Vec4 other) {
        return x * other.x + y * other.y + z * other.z + w * other.w;
    }
}
