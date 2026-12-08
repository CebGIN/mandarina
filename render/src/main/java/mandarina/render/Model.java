package mandarina.render;

import java.util.Objects;

/**
 * Modelo compartible: una malla en CPU y, opcionalmente, una textura.
 *
 * <p>Es un dato, no un recurso de GPU. Varias entidades pueden apuntar al mismo
 * {@code Model}; el renderer sube una sola {@link Mesh} y una sola
 * {@link Texture} por modelo. El color por entidad se aplica con
 * {@link MeshRenderer#tint()}.
 *
 * @param mesh    geometría
 * @param texture textura difusa, o {@code null} para usar blanco
 */
public record Model(MeshData mesh, TextureData texture) {

    /** Cubo unitario sin textura, compartido por la demo y los ejemplos. */
    public static final Model CUBE = new Model(MeshData.cube(), null);

    public Model {
        Objects.requireNonNull(mesh, "mesh");
    }

    public boolean textured() {
        return texture != null;
    }
}
