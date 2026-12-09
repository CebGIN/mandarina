package mandarina.collision;

import mandarina.math.Mat4;
import mandarina.math.Vec3;

import java.util.Objects;
import java.util.Optional;

/**
 * Caja orientada en el mundo, construida a partir de un {@link Aabb} local y
 * una matriz de mundo.
 *
 * <p>Es exacta para matrices {@code T * R * S}: los ejes son las columnas
 * normalizadas de la parte 3x3 y los semiejes incorporan la escala. Con
 * matrices que introduzcan cizalladura (shear), la caja es una aproximación
 * orientada; el raycast de {@link CollisionWorld} sigue siendo exacto porque
 * usa la inversa completa.
 */
public final class OrientedBox {

    private static final float EPSILON = 1e-8f;

    private final Vec3 center;
    private final Vec3 axisX;
    private final Vec3 axisY;
    private final Vec3 axisZ;
    private final Vec3 halfExtents;

    private OrientedBox(Vec3 center, Vec3 axisX, Vec3 axisY, Vec3 axisZ, Vec3 halfExtents) {
        this.center = center;
        this.axisX = axisX;
        this.axisY = axisY;
        this.axisZ = axisZ;
        this.halfExtents = halfExtents;
    }

    public static OrientedBox from(Mat4 matrix, Aabb local) {
        Objects.requireNonNull(matrix, "matrix");
        Objects.requireNonNull(local, "local");

        Vec3 localCenter = local.center();
        Vec3 center = matrix.transformPoint(localCenter);
        Vec3 localHalf = local.halfExtents();

        Vec3 rawX = matrix.transformDirection(new Vec3(1, 0, 0));
        Vec3 rawY = matrix.transformDirection(new Vec3(0, 1, 0));
        Vec3 rawZ = matrix.transformDirection(new Vec3(0, 0, 1));

        float lengthX = rawX.length();
        float lengthY = rawY.length();
        float lengthZ = rawZ.length();

        Vec3 axisX = lengthX > EPSILON ? rawX.scale(1f / lengthX) : new Vec3(1, 0, 0);
        Vec3 axisY = lengthY > EPSILON ? rawY.scale(1f / lengthY) : new Vec3(0, 1, 0);
        Vec3 axisZ = lengthZ > EPSILON ? rawZ.scale(1f / lengthZ) : new Vec3(0, 0, 1);

        Vec3 halfExtents = new Vec3(
                localHalf.x() * lengthX,
                localHalf.y() * lengthY,
                localHalf.z() * lengthZ
        );

        return new OrientedBox(center, axisX, axisY, axisZ, halfExtents);
    }

    public Vec3 center() {
        return center;
    }

    public Vec3 axisX() {
        return axisX;
    }

    public Vec3 axisY() {
        return axisY;
    }

    public Vec3 axisZ() {
        return axisZ;
    }

    public Vec3 halfExtents() {
        return halfExtents;
    }

    /** Devuelve una copia desplazada; los ejes no cambian. */
    public OrientedBox translated(Vec3 offset) {
        return new OrientedBox(center.add(offset), axisX, axisY, axisZ, halfExtents);
    }

    /** AABB mundial conservador que contiene la caja orientada. */
    public Aabb worldBounds() {
        Vec3 ex = axisX.scale(halfExtents.x());
        Vec3 ey = axisY.scale(halfExtents.y());
        Vec3 ez = axisZ.scale(halfExtents.z());

        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        float maxZ = Float.NEGATIVE_INFINITY;

        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    Vec3 corner = center
                            .add(ex.scale(sx))
                            .add(ey.scale(sy))
                            .add(ez.scale(sz));
                    minX = Math.min(minX, corner.x());
                    minY = Math.min(minY, corner.y());
                    minZ = Math.min(minZ, corner.z());
                    maxX = Math.max(maxX, corner.x());
                    maxY = Math.max(maxY, corner.y());
                    maxZ = Math.max(maxZ, corner.z());
                }
            }
        }
        return new Aabb(new Vec3(minX, minY, minZ), new Vec3(maxX, maxY, maxZ));
    }

    public boolean intersects(OrientedBox other) {
        return penetration(other).isPresent();
    }

    /**
     * Penetración mínima por SAT.
     *
     * <p>El vector {@link Penetration#normal()} apunta desde {@code other}
     * hacia {@code this}: mover {@code this} por {@code normal * depth} lo saca
     * de la otra caja.
     */
    public Optional<Penetration> penetration(OrientedBox other) {
        Objects.requireNonNull(other, "other");
        if (!worldBounds().intersects(other.worldBounds())) {
            return Optional.empty();
        }

        Vec3 translation = other.center.sub(center);
        float minOverlap = Float.POSITIVE_INFINITY;
        Vec3 minAxis = null;

        Vec3[] axesA = {axisX, axisY, axisZ};
        Vec3[] axesB = {other.axisX, other.axisY, other.axisZ};

        for (Vec3 axis : axesA) {
            AxisResult result = testAxis(axis, other, translation);
            if (result == null) {
                return Optional.empty();
            }
            if (result.overlap < minOverlap) {
                minOverlap = result.overlap;
                minAxis = result.axis;
            }
        }
        for (Vec3 axis : axesB) {
            AxisResult result = testAxis(axis, other, translation);
            if (result == null) {
                return Optional.empty();
            }
            if (result.overlap < minOverlap) {
                minOverlap = result.overlap;
                minAxis = result.axis;
            }
        }

        for (Vec3 a : axesA) {
            for (Vec3 b : axesB) {
                Vec3 cross = a.cross(b);
                if (cross.lengthSquared() < EPSILON) {
                    continue;
                }
                AxisResult result = testAxis(cross.normalize(), other, translation);
                if (result == null) {
                    return Optional.empty();
                }
                if (result.overlap < minOverlap) {
                    minOverlap = result.overlap;
                    minAxis = result.axis;
                }
            }
        }

        if (minAxis == null || minOverlap < 0) {
            return Optional.empty();
        }
        return Optional.of(new Penetration(minAxis, minOverlap));
    }

    private AxisResult testAxis(Vec3 rawAxis, OrientedBox other, Vec3 translation) {
        Vec3 axis = rawAxis.normalize();
        if (axis.lengthSquared() < EPSILON) {
            return null;
        }
        float distance = Math.abs(translation.dot(axis));
        float radiusA = projectionRadius(axis);
        float radiusB = other.projectionRadius(axis);
        float overlap = radiusA + radiusB - distance;
        if (overlap <= 0) {
            return null;
        }
        // La normal apunta de la otra caja hacia esta.
        Vec3 oriented = translation.dot(axis) > 0 ? axis.negate() : axis;
        return new AxisResult(oriented, overlap);
    }

    private float projectionRadius(Vec3 axis) {
        return Math.abs(axisX.dot(axis)) * halfExtents.x()
                + Math.abs(axisY.dot(axis)) * halfExtents.y()
                + Math.abs(axisZ.dot(axis)) * halfExtents.z();
    }

    private record AxisResult(Vec3 axis, float overlap) {
    }
}
