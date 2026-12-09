package mandarina.ecs;

import mandarina.math.Transform;
import mandarina.math.Vec3;

/**
 * Instantánea de la {@link Transform} al principio del último paso fijo.
 *
 * <p>La usa {@link InterpolationSystem} y {@link WorldMatrices#interpolatedMatrix}
 * para dibujar entre dos estados de simulación. Es un componente opcional: si
 * una entidad no lo tiene, el renderer usa su transformación actual.
 *
 * <p>El contenedor es mutable para no asignar un objeto por entidad y por paso,
 * pero su {@link #transform()} debe tratarse como solo lectura. Los valores se
 * copian en {@link #set(Transform)}, no se guarda la referencia.
 */
public final class PreviousTransform {

    private final Transform transform = new Transform();

    /** Crea una instantánea en el origen. */
    public PreviousTransform() {
    }

    /**
     * @param source transformación que se copia
     */
    public PreviousTransform(Transform source) {
        set(source);
    }

    /**
     * Copia los valores de la transformación indicada.
     *
     * @param source estado actual
     * @return este contenedor, para encadenar
     */
    public PreviousTransform set(Transform source) {
        if (source == null) {
            throw new IllegalArgumentException("source no puede ser nulo");
        }
        transform.position = new Vec3(source.position.x(), source.position.y(), source.position.z());
        transform.rotation = new Vec3(source.rotation.x(), source.rotation.y(), source.rotation.z());
        transform.scale = new Vec3(source.scale.x(), source.scale.y(), source.scale.z());
        return this;
    }

    /**
     * @return la transformación guardada; no debe modificarse
     */
    public Transform transform() {
        return transform;
    }
}
