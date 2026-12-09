package mandarina.ecs;

import mandarina.math.Mat4;

import java.util.Objects;

/**
 * Componente espacial canónico: una matriz de mundo completa.
 *
 * <p>Es la fuente de verdad para la colisión y para el nuevo código. Un
 * consumidor que ya tenga una matriz (por ejemplo, de una animación o de un
 * editor) la guarda aquí y el renderer y la colisión usan exactamente la misma.
 *
 * <p>La demo mantiene {@link mandarina.math.Transform} como atajo de
 * compatibilidad; si una entidad tiene ambos componentes, gana
 * {@code MatrixTransform}. No mezcles ambos en una entidad nueva.
 *
 * @param matrix matriz de mundo en orden de columnas
 */
public record MatrixTransform(Mat4 matrix) {

    public MatrixTransform {
        Objects.requireNonNull(matrix, "matrix");
    }

    /** Atajo desde el componente de posición/rotación/escala. */
    public static MatrixTransform from(mandarina.math.Transform transform) {
        return new MatrixTransform(Objects.requireNonNull(transform, "transform").toMatrix());
    }
}
