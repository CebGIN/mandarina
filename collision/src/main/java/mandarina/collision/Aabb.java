package mandarina.collision;

import mandarina.math.Mat4;
import mandarina.math.Vec3;

import java.util.Objects;

/**
 * Caja alineada a los ejes en espacio local.
 *
 * <p>Es la forma que declara un {@link BoxCollider}. La colisión la transforma
 * con la matriz de la entidad para obtener un {@link OrientedBox} en el mundo.
 */
public record Aabb(Vec3 min, Vec3 max) {

    public Aabb {
        Objects.requireNonNull(min, "min");
        Objects.requireNonNull(max, "max");
        if (min.x() > max.x() || min.y() > max.y() || min.z() > max.z()) {
            throw new IllegalArgumentException("AABB inválida: min " + min + " > max " + max);
        }
        if (!finite(min) || !finite(max)) {
            throw new IllegalArgumentException("AABB con valores no finitos");
        }
    }

    public static Aabb fromCenter(Vec3 center, Vec3 halfExtents) {
        Objects.requireNonNull(center, "center");
        Objects.requireNonNull(halfExtents, "halfExtents");
        Vec3 half = new Vec3(
                Math.abs(halfExtents.x()),
                Math.abs(halfExtents.y()),
                Math.abs(halfExtents.z())
        );
        return new Aabb(center.sub(half), center.add(half));
    }

    public Vec3 center() {
        return new Vec3(
                (min.x() + max.x()) * 0.5f,
                (min.y() + max.y()) * 0.5f,
                (min.z() + max.z()) * 0.5f
        );
    }

    public Vec3 halfExtents() {
        return new Vec3(
                (max.x() - min.x()) * 0.5f,
                (max.y() - min.y()) * 0.5f,
                (max.z() - min.z()) * 0.5f
        );
    }

    public Vec3 size() {
        return new Vec3(max.x() - min.x(), max.y() - min.y(), max.z() - min.z());
    }

    public Aabb translated(Vec3 offset) {
        return new Aabb(min.add(offset), max.add(offset));
    }

    public Aabb expanded(float amount) {
        if (amount < 0 || !Float.isFinite(amount)) {
            throw new IllegalArgumentException("La expansión debe ser finita y >= 0: " + amount);
        }
        return new Aabb(
                new Vec3(min.x() - amount, min.y() - amount, min.z() - amount),
                new Vec3(max.x() + amount, max.y() + amount, max.z() + amount)
        );
    }

    /** AABB mundial conservador: transforma las 8 esquinas y las encierra. */
    public Aabb transformed(Mat4 matrix) {
        Objects.requireNonNull(matrix, "matrix");
        float[] corners = corners();
        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        float maxZ = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < corners.length; i += 3) {
            Vec3 point = matrix.transformPoint(new Vec3(corners[i], corners[i + 1], corners[i + 2]));
            minX = Math.min(minX, point.x());
            minY = Math.min(minY, point.y());
            minZ = Math.min(minZ, point.z());
            maxX = Math.max(maxX, point.x());
            maxY = Math.max(maxY, point.y());
            maxZ = Math.max(maxZ, point.z());
        }
        return new Aabb(new Vec3(minX, minY, minZ), new Vec3(maxX, maxY, maxZ));
    }

    public boolean contains(Vec3 point) {
        return point.x() >= min.x() && point.x() <= max.x()
                && point.y() >= min.y() && point.y() <= max.y()
                && point.z() >= min.z() && point.z() <= max.z();
    }

    public boolean intersects(Aabb other) {
        return min.x() <= other.max.x() && max.x() >= other.min.x()
                && min.y() <= other.max.y() && max.y() >= other.min.y()
                && min.z() <= other.max.z() && max.z() >= other.min.z();
    }

    /** Las 8 esquinas en orden x, y, z; reutilizable por OBB y debug. */
    public float[] corners() {
        return new float[]{
                min.x(), min.y(), min.z(),
                max.x(), min.y(), min.z(),
                max.x(), max.y(), min.z(),
                min.x(), max.y(), min.z(),
                min.x(), min.y(), max.z(),
                max.x(), min.y(), max.z(),
                max.x(), max.y(), max.z(),
                min.x(), max.y(), max.z()
        };
    }

    private static boolean finite(Vec3 vector) {
        return Float.isFinite(vector.x()) && Float.isFinite(vector.y()) && Float.isFinite(vector.z());
    }
}
