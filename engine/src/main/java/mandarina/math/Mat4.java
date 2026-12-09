package mandarina.math;

import java.util.Arrays;

/**
 * Matriz 4x4 en orden de columnas, como espera OpenGL.
 *
 * <p>El índice de {@code m[columna * 4 + fila]}. Las multiplicaciones se leen
 * de izquierda a derecha: {@code a.multiply(b)} aplica primero {@code b} y
 * luego {@code a} a un vector columna.
 */
public final class Mat4 {

    private final float[] values;

    private Mat4(float[] values) {
        this.values = values;
    }

    /** @return la matriz identidad */
    public static Mat4 identity() {
        float[] m = new float[16];
        m[0] = 1;
        m[5] = 1;
        m[10] = 1;
        m[15] = 1;
        return new Mat4(m);
    }

    /** @param translation desplazamiento
     *  @return una matriz de traslación */
    public static Mat4 translation(Vec3 translation) {
        Mat4 matrix = identity();
        matrix.values[12] = translation.x();
        matrix.values[13] = translation.y();
        matrix.values[14] = translation.z();
        return matrix;
    }

    /**
     * Construye una matriz a partir de sus ejes y una traslación. Los ejes no
     * tienen que ser unitarios: su longitud se convierte en escala.
     *
     * @param xAxis       vector de la columna X
     * @param yAxis       vector de la columna Y
     * @param zAxis       vector de la columna Z
     * @param translation columna de traslación
     * @return la matriz de base
     */
    public static Mat4 basis(Vec3 xAxis, Vec3 yAxis, Vec3 zAxis, Vec3 translation) {
        if (xAxis == null || yAxis == null || zAxis == null || translation == null) {
            throw new IllegalArgumentException("Los ejes y la traslación no pueden ser nulos");
        }
        float[] m = new float[16];
        m[0] = xAxis.x();
        m[1] = xAxis.y();
        m[2] = xAxis.z();
        m[4] = yAxis.x();
        m[5] = yAxis.y();
        m[6] = yAxis.z();
        m[8] = zAxis.x();
        m[9] = zAxis.y();
        m[10] = zAxis.z();
        m[12] = translation.x();
        m[13] = translation.y();
        m[14] = translation.z();
        m[15] = 1;
        return new Mat4(m);
    }

    /** @param scale escala por eje
     *  @return una matriz de escala */
    public static Mat4 scale(Vec3 scale) {
        float[] m = new float[16];
        m[0] = scale.x();
        m[5] = scale.y();
        m[10] = scale.z();
        m[15] = 1;
        return new Mat4(m);
    }

    /** @param uniform escala uniforme
     *  @return una matriz de escala */
    public static Mat4 scale(float uniform) {
        return scale(new Vec3(uniform, uniform, uniform));
    }

    /** @param radians ángulo en radianes
     *  @return rotación alrededor de X */
    public static Mat4 rotationX(float radians) {
        float c = (float) Math.cos(radians);
        float s = (float) Math.sin(radians);
        float[] m = new float[16];
        m[0] = 1;
        m[5] = c;
        m[6] = s;
        m[9] = -s;
        m[10] = c;
        m[15] = 1;
        return new Mat4(m);
    }

    /** @param radians ángulo en radianes
     *  @return rotación alrededor de Y */
    public static Mat4 rotationY(float radians) {
        float c = (float) Math.cos(radians);
        float s = (float) Math.sin(radians);
        float[] m = new float[16];
        m[0] = c;
        m[2] = -s;
        m[5] = 1;
        m[8] = s;
        m[10] = c;
        m[15] = 1;
        return new Mat4(m);
    }

    /** @param radians ángulo en radianes
     *  @return rotación alrededor de Z */
    public static Mat4 rotationZ(float radians) {
        float c = (float) Math.cos(radians);
        float s = (float) Math.sin(radians);
        float[] m = new float[16];
        m[0] = c;
        m[1] = s;
        m[4] = -s;
        m[5] = c;
        m[10] = 1;
        m[15] = 1;
        return new Mat4(m);
    }

    /**
     * Proyección en perspectiva con campo de visión vertical.
     *
     * @param fovYRadians ángulo vertical total, en radianes
     * @param aspect      ancho / alto
     * @param near        plano cercano
     * @param far         plano lejano
     * @return la matriz de proyección
     */
    public static Mat4 perspective(float fovYRadians, float aspect, float near, float far) {
        if (aspect <= 0 || near <= 0 || far <= near || fovYRadians <= 0) {
            throw new IllegalArgumentException("Parámetros de perspectiva inválidos: fov=" + fovYRadians
                    + ", aspect=" + aspect + ", near=" + near + ", far=" + far);
        }
        float f = (float) (1.0 / Math.tan(fovYRadians / 2.0));
        float[] m = new float[16];
        m[0] = f / aspect;
        m[5] = f;
        m[10] = (far + near) / (near - far);
        m[11] = -1;
        m[14] = (2 * far * near) / (near - far);
        return new Mat4(m);
    }

    /** Matriz de vista mirando desde {@code eye} hacia {@code center}.
     *
     * @param eye    posición de la cámara
     * @param center objetivo
     * @param up     vector arriba
     * @return la matriz de vista
     */
    public static Mat4 lookAt(Vec3 eye, Vec3 center, Vec3 up) {
        Vec3 forward = center.sub(eye).normalize();
        Vec3 right = forward.cross(up).normalize();
        if (right.lengthSquared() == 0) {
            throw new IllegalArgumentException("lookAt: el vector 'up' es paralelo a la dirección de vista");
        }
        Vec3 trueUp = right.cross(forward);

        float[] m = new float[16];
        m[0] = right.x();
        m[4] = right.y();
        m[8] = right.z();
        m[12] = -right.dot(eye);

        m[1] = trueUp.x();
        m[5] = trueUp.y();
        m[9] = trueUp.z();
        m[13] = -trueUp.dot(eye);

        m[2] = -forward.x();
        m[6] = -forward.y();
        m[10] = -forward.z();
        m[14] = forward.dot(eye);

        m[15] = 1;
        return new Mat4(m);
    }

    /** Multiplicación de matrices: {@code this * other}.
     *
     * @param other matriz de la derecha
     * @return el producto
     */
    public Mat4 multiply(Mat4 other) {
        float[] result = new float[16];
        for (int col = 0; col < 4; col++) {
            for (int row = 0; row < 4; row++) {
                float sum = 0;
                for (int k = 0; k < 4; k++) {
                    sum += values[k * 4 + row] * other.values[col * 4 + k];
                }
                result[col * 4 + row] = sum;
            }
        }
        return new Mat4(result);
    }

    /**
     * Inversa general 4x4.
     *
     * @throws IllegalArgumentException si la matriz es singular
     */
    public Mat4 inverse() {
        double a00 = values[0];
        double a01 = values[4];
        double a02 = values[8];
        double a03 = values[12];
        double a10 = values[1];
        double a11 = values[5];
        double a12 = values[9];
        double a13 = values[13];
        double a20 = values[2];
        double a21 = values[6];
        double a22 = values[10];
        double a23 = values[14];
        double a30 = values[3];
        double a31 = values[7];
        double a32 = values[11];
        double a33 = values[15];

        double b00 = a00 * a11 - a01 * a10;
        double b01 = a00 * a12 - a02 * a10;
        double b02 = a00 * a13 - a03 * a10;
        double b03 = a01 * a12 - a02 * a11;
        double b04 = a01 * a13 - a03 * a11;
        double b05 = a02 * a13 - a03 * a12;
        double b06 = a20 * a31 - a21 * a30;
        double b07 = a20 * a32 - a22 * a30;
        double b08 = a20 * a33 - a23 * a30;
        double b09 = a21 * a32 - a22 * a31;
        double b10 = a21 * a33 - a23 * a31;
        double b11 = a22 * a33 - a23 * a32;

        double determinant = b00 * b11 - b01 * b10 + b02 * b09
                + b03 * b08 - b04 * b07 + b05 * b06;
        if (Math.abs(determinant) < 1e-12) {
            throw new IllegalArgumentException("La matriz no es invertible (determinante ~ 0)");
        }
        double sign = 1.0 / determinant;

        float[] result = new float[16];
        result[0] = (float) ((a11 * b11 - a12 * b10 + a13 * b09) * sign);
        result[1] = (float) ((a12 * b08 - a10 * b11 - a13 * b07) * sign);
        result[2] = (float) ((a10 * b10 - a11 * b08 + a13 * b06) * sign);
        result[3] = (float) ((a11 * b07 - a10 * b09 - a12 * b06) * sign);

        result[4] = (float) ((a02 * b10 - a01 * b11 - a03 * b09) * sign);
        result[5] = (float) ((a00 * b11 - a02 * b08 + a03 * b07) * sign);
        result[6] = (float) ((a01 * b08 - a00 * b10 - a03 * b06) * sign);
        result[7] = (float) ((a00 * b09 - a01 * b07 + a02 * b06) * sign);

        result[8] = (float) ((a31 * b05 - a32 * b04 + a33 * b03) * sign);
        result[9] = (float) ((a32 * b02 - a30 * b05 - a33 * b01) * sign);
        result[10] = (float) ((a30 * b04 - a31 * b02 + a33 * b00) * sign);
        result[11] = (float) ((a31 * b01 - a30 * b03 - a32 * b00) * sign);

        result[12] = (float) ((a22 * b04 - a21 * b05 - a23 * b03) * sign);
        result[13] = (float) ((a20 * b05 - a22 * b02 + a23 * b01) * sign);
        result[14] = (float) ((a21 * b02 - a20 * b04 - a23 * b00) * sign);
        result[15] = (float) ((a20 * b03 - a21 * b01 + a22 * b00) * sign);

        return new Mat4(result);
    }

    /** @return la traspuesta */
    public Mat4 transpose() {
        float[] result = new float[16];
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                result[col * 4 + row] = values[row * 4 + col];
            }
        }
        return new Mat4(result);
    }

    /**
     * Matriz de normales: inversa traspuesta.
     *
     * @return la inversa traspuesta
     */
    public Mat4 inverseTranspose() {
        return inverse().transpose();
    }

    /** Transforma un punto (w = 1) y divide por w si hace falta.
     *
     * @param point punto de entrada
     * @return el punto transformado
     */
    public Vec3 transformPoint(Vec3 point) {
        float x = values[0] * point.x() + values[4] * point.y() + values[8] * point.z() + values[12];
        float y = values[1] * point.x() + values[5] * point.y() + values[9] * point.z() + values[13];
        float z = values[2] * point.x() + values[6] * point.y() + values[10] * point.z() + values[14];
        float w = values[3] * point.x() + values[7] * point.y() + values[11] * point.z() + values[15];
        if (w != 0 && w != 1) {
            return new Vec3(x / w, y / w, z / w);
        }
        return new Vec3(x, y, z);
    }

    /** Transforma una dirección (w = 0), sin traslación.
     *
     * @param direction dirección de entrada
     * @return la dirección transformada
     */
    public Vec3 transformDirection(Vec3 direction) {
        return new Vec3(
                values[0] * direction.x() + values[4] * direction.y() + values[8] * direction.z(),
                values[1] * direction.x() + values[5] * direction.y() + values[9] * direction.z(),
                values[2] * direction.x() + values[6] * direction.y() + values[10] * direction.z()
        );
    }

    /** Valor en la fila y columna indicadas (base 0).
     *
     * @param row    fila
     * @param column columna
     * @return el valor
     */
    public float get(int row, int column) {
        return values[column * 4 + row];
    }

    /** Copia en orden de columnas, lista para {@code glUniformMatrix4fv}.
     *
     * @return una copia de los 16 valores
     */
    public float[] toArray() {
        return Arrays.copyOf(values, 16);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Mat4 matrix && Arrays.equals(values, matrix.values);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(values);
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder("Mat4[\n");
        for (int row = 0; row < 4; row++) {
            builder.append("  ");
            for (int col = 0; col < 4; col++) {
                builder.append(String.format(java.util.Locale.ROOT, "%8.3f", get(row, col)));
            }
            builder.append('\n');
        }
        return builder.append(']').toString();
    }
}
