package mandarina.math;

/** Vector 3D inmutable de precisión simple.
 *
 * @param x componente X
 * @param y componente Y
 * @param z componente Z
 */
public record Vec3(float x, float y, float z) {

    public static final Vec3 ZERO = new Vec3(0, 0, 0);
    public static final Vec3 ONE = new Vec3(1, 1, 1);
    public static final Vec3 UP = new Vec3(0, 1, 0);

    public Vec3 add(Vec3 other) {
        return new Vec3(x + other.x, y + other.y, z + other.z);
    }

    public Vec3 sub(Vec3 other) {
        return new Vec3(x - other.x, y - other.y, z - other.z);
    }

    public Vec3 scale(float scalar) {
        return new Vec3(x * scalar, y * scalar, z * scalar);
    }

    public Vec3 mul(Vec3 other) {
        return new Vec3(x * other.x, y * other.y, z * other.z);
    }

    public Vec3 negate() {
        return new Vec3(-x, -y, -z);
    }

    public float dot(Vec3 other) {
        return x * other.x + y * other.y + z * other.z;
    }

    public Vec3 cross(Vec3 other) {
        return new Vec3(
                y * other.z - z * other.y,
                z * other.x - x * other.z,
                x * other.y - y * other.x
        );
    }

    public float lengthSquared() {
        return dot(this);
    }

    public float length() {
        return (float) Math.sqrt(lengthSquared());
    }

    /** Devuelve un vector unitario; un vector nulo se queda en cero.
     *
     * @return el vector normalizado
     */
    public Vec3 normalize() {
        float length = length();
        return length == 0 ? ZERO : scale(1f / length);
    }

    public Vec3 lerp(Vec3 other, float t) {
        return new Vec3(
                x + (other.x - x) * t,
                y + (other.y - y) * t,
                z + (other.z - z) * t
        );
    }

    public Vec3 withY(float newY) {
        return new Vec3(x, newY, z);
    }

    /**
     * Transforma esta normal usando la inversa traspuesta de la matriz del
     * modelo. El resultado se normaliza.
     *
     * @param inverseTranspose inversa traspuesta de la matriz del modelo
     * @return la normal en espacio de mundo
     */
    public Vec3 transformNormal(Mat4 inverseTranspose) {
        return inverseTranspose.transformDirection(this).normalize();
    }

    @Override
    public String toString() {
        return "Vec3(" + x + ", " + y + ", " + z + ")";
    }
}
