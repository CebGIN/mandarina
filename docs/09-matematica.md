# Matemática

Mandarina no usa JOML. La matemática necesaria para la demo está en
`engine/src/main/java/mandarina/math` y se prueba con tests numéricos.

## 1. `Vec3`

Record inmutable de tres `float`:

```java
Vec3 a = new Vec3(1, 2, 3);
Vec3 b = new Vec3(4, 5, 6);

a.add(b);        // (5, 7, 9)
a.sub(b);        // (-3, -3, -3)
a.scale(2);      // (2, 4, 6)
a.dot(b);        // 32
a.cross(b);      // (-3, 6, -3)
a.length();      // raíz de 14
a.normalize();   // unitario; cero si el vector es cero
a.lerp(b, 0.5f); // interpolación
```

Constantes: `Vec3.ZERO`, `Vec3.ONE`, `Vec3.UP`.

## 2. `Vec4`

Se usa para transformar puntos con `w` explícito. `xyz()` devuelve la parte
espacial.

## 3. `Mat4`

Matriz 4x4 en **orden de columnas**, como OpenGL:

```text
m[columna * 4 + fila]
```

Construcciones:

| Método | Resultado |
|---|---|
| `Mat4.identity()` | Identidad |
| `Mat4.translation(v)` | Traslación |
| `Mat4.basis(x, y, z, t)` | Ejes y traslación, sin exigir unitarios |
| `Mat4.scale(v)` / `scale(float)` | Escala |
| `Mat4.rotationX/Y/Z(rad)` | Rotación alrededor de un eje |
| `Mat4.perspective(fovY, aspect, near, far)` | Proyección |
| `Mat4.lookAt(eye, center, up)` | Vista |

Operaciones:

```java
Mat4 model = Mat4.translation(new Vec3(0, 0, 0)).multiply(Mat4.scale(2));
Vec3 point = model.transformPoint(new Vec3(1, 0, 0));
Vec3 direction = model.transformDirection(new Vec3(1, 0, 0));
float value = model.get(row, column);
float[] raw = model.toArray(); // column-major, para glUniformMatrix4fv
```

`multiply` se lee de izquierda a derecha: `A.multiply(B)` aplica primero `B` y
luego `A` a un vector columna.

`Mat4.basis` construye una matriz directamente desde sus columnas. La longitud
de cada eje actúa como escala. Se usa para orientar billboards a la cámara sin
pasar por ángulos de Euler.

### Inversa, traspuesta y normales

```java
Mat4 inverse = model.inverse();
Mat4 transpose = model.transpose();
Mat4 normalMatrix = model.inverseTranspose();

Vec3 localNormal = new Vec3(0, 1, 0);
Vec3 worldNormal = localNormal.transformNormal(normalMatrix);
```

- `inverse()` lanza `IllegalArgumentException` si la matriz es singular.
- `inverseTranspose()` es la matriz correcta para normales con escala no
  uniforme.
- `transformNormal` normaliza el resultado.
- La colisión usa `inverse()` para llevar rayos al espacio local y
  `inverseTranspose()` para devolver normales al mundo.

### Proyección

```java
Mat4 projection = Mat4.perspective(
        (float) Math.toRadians(60),
        (float) width / height,
        0.1f,
        300f
);
```

El campo de visión es **vertical**. El aspect es ancho/alto. La matriz resultante
mapea el espacio de vista a clip con `z` en `[-1, 1]` (OpenGL).

### Vista

```java
Mat4 view = Mat4.lookAt(
        new Vec3(0, 2, 10),  // ojo
        Vec3.ZERO,           // objetivo
        Vec3.UP              // arriba
);
```

Si `up` es paralelo a la dirección de vista, `lookAt` lanza
`IllegalArgumentException`: no hay una orientación única.

## 4. `Transform`

Es el componente que usa la demo:

```java
public final class Transform {
    public Vec3 position;
    public Vec3 rotation; // Euler en radianes
    public Vec3 scale;
    public Mat4 toMatrix();
    public Transform copy();
    public static Transform lerp(Transform from, Transform to, float t);
}
```

El orden de composición es:

```text
T * Ry * Rx * Rz * S
```

Es decir: escala, rotación Z, rotación X, rotación Y y traslación. Es suficiente
para la demo y fácil de razonar. Si en el futuro hacen falta rotaciones
compuestas serias, el siguiente paso es un cuaternión, no más ángulos de Euler.

`Transform.lerp` interpola posición, rotación y escala. La rotación se interpola
en Euler componente a componente; para giros que cruzan `±PI` puede tomar el
camino largo. Es la base de `WorldMatrices.interpolatedMatrix` y de la
interpolación de render opt-in.

## 5. Convenciones

- **Radianes** en toda la API. La demo convierte desde grados solo si hace falta.
- **`float`** para el render; no hay `double` en las matrices.
- **Column-major** de principio a fin; no se transpone al subir a OpenGL.
- **Y hacia arriba**, cámara mirando hacia `-Z` en espacio de vista.
- Los colores son `Vec3` en `[0, 1]`.

## 6. Tests

`Mat4Test` verifica:

- identidad y traslación;
- rotación Y de 90°;
- forma de la perspectiva y parámetros inválidos;
- `lookAt` coloca el objetivo en `-Z`;
- orden de multiplicación;
- composición de `Transform`;
- copia e interpolación de `Transform`;
- operaciones de `Vec3`.

Los tests usan una tolerancia de `1e-5` para `float`. No compares matrices con
`equals` salvo que sean exactamente la misma; usa componentes con tolerancia.

## 7. Por qué no JOML

- El motor necesita muy poco: vectores, matrices, perspectiva y `lookAt`.
- Una dependencia menos que explicar y versionar.
- Es material didáctico: se ve de dónde sale cada número.
- Si el proyecto crece, JOML se puede adoptar sin cambiar el ECS ni el bucle;
  solo habría que adaptar `Transform` y el renderer.

El coste es que la matemática propia hay que probarla. Por eso los tests están
desde el primer commit y cubren los casos que el renderer usa.
