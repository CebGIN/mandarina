package mandarina.collision;

import mandarina.math.Vec3;

import java.util.Objects;

/**
 * Caja de colisión local asociada a una entidad.
 *
 * <p>La forma es un {@link Aabb} local; la matriz de la entidad la convierte en
 * un {@link OrientedBox} en el mundo. El visual y la colisión son
 * independientes: una entidad puede tener un modelo distinto de su caja.
 *
 * @param localBounds caja local
 * @param offset      desplazamiento local del centro de la caja
 * @param layer       capa de bits del collider
 * @param trigger     si es un trigger (no bloquea movimiento)
 */
public record BoxCollider(Aabb localBounds, Vec3 offset, int layer, boolean trigger) {

    public static final int DEFAULT_LAYER = 1;

    public BoxCollider {
        Objects.requireNonNull(localBounds, "localBounds");
        Objects.requireNonNull(offset, "offset");
        if (layer == 0) {
            throw new IllegalArgumentException("La capa del collider no puede ser 0");
        }
    }

    public BoxCollider(Aabb localBounds) {
        this(localBounds, Vec3.ZERO, DEFAULT_LAYER, false);
    }

    public BoxCollider(Aabb localBounds, int layer) {
        this(localBounds, Vec3.ZERO, layer, false);
    }

    public BoxCollider(Aabb localBounds, Vec3 offset, int layer) {
        this(localBounds, offset, layer, false);
    }

    /** Caja local desplazada, lista para transformar. */
    public Aabb offsetBounds() {
        return localBounds.translated(offset);
    }

    /** Devuelve una copia marcada como trigger. */
    public BoxCollider asTrigger() {
        return new BoxCollider(localBounds, offset, layer, true);
    }
}
