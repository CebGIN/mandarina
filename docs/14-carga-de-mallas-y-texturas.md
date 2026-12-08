# Carga de mallas y texturas

Mandarina separa **datos de CPU** y **recursos de GPU**:

```text
assets/models/crate.obj ── ObjLoader ──► MeshData ─┐
assets/textures/crate.png ─ ImageIO ──► TextureData ─┼──► Model ──► MeshRenderer
                                                     │
                                         Renderer3D  └──► Mesh + Texture en GPU
```

La ventaja es que un modelo se puede cargar, inspeccionar y probar antes de que
exista una ventana. El renderer decide cuándo subirlo a OpenGL y lo hace una
sola vez por modelo.

## 1. Formatos soportados

| Recurso | Formato | Cargador |
|---|---|---|
| Malla | Wavefront OBJ (`.obj`) | `ObjLoader` |
| Textura | PNG, JPEG, GIF, BMP | `ImageLoader` / `ImageIO` |

No se cargan glTF, FBX, DAE ni archivos `.mtl`. Un OBJ produce una sola malla y
la textura se indica explícitamente al crear el `Model`.

## 2. `MeshData`: geometría en CPU

`MeshData` guarda vértices intercalados y triángulos:

```text
posición (3 floats) + normal (3 floats) + UV (2 floats) = 8 floats
índices: int[] de triángulos
```

```java
MeshData cube = MeshData.cube();       // cubo unitario con UV
int vertices = cube.vertexCount();     // 24
int indices = cube.indexCount();       // 36
Vec3 min = cube.boundsMin();
Vec3 max = cube.boundsMax();
```

Es inmutable desde fuera: las arrays se copian al construir y las accessors
devuelven copias. `hasTexCoords()` indica si el OBJ traía `vt` reales.

## 3. OBJ: qué se interpreta

Subconjunto de Wavefront OBJ:

- `v x y z`
- `vt u v`
- `vn x y z`
- `f` con caras de 3 o más vértices.
- Formatos de cara `v`, `v/vt`, `v//vn`, `v/vt/vn`.
- Índices negativos, relativos al final de la lista actual.
- Comentarios `#` y líneas vacías.
- Se ignoran `o`, `g`, `s`, `usemtl`, `mtllib` y directivas desconocidas.

Comportamiento:

- Las caras de 4 o más vértices se triangulan en abanico.
- Los vértices se deduplican por `(posición, UV, normal)`.
- Si falta una normal, se calcula acumulando las normales de las caras que usan
  esa posición (sombreado suave).
- Si falta una UV, se usa `(0, 0)`. Si cargas una textura sobre una malla sin
  UV, `Assets` avisa y la textura se verá como un color plano.
- Los errores indican `archivo:línea` cuando el cargador se usa a través de
  `Assets`; `ObjLoader` por sí solo indica la línea.

Ejemplo mínimo:

```java
MeshData mesh = ObjLoader.loadText("""
        v 0 0 0
        v 1 0 0
        v 0 1 0
        vt 0 0
        vt 1 0
        vt 0 1
        vn 0 0 1
        f 1/1/1 2/2/1 3/3/1
        """);
```

### Convenciones

- Unidades arbitrarias; la demo usa cubos de lado 1.
- `Y` hacia arriba.
- UV con origen en la esquina inferior izquierda, como OpenGL.
- Sin corrección de escala ni centrado automático: el modelo se dibuja tal cual.

## 4. Texturas: `TextureData` e `ImageLoader`

`ImageLoader` usa `ImageIO` del JDK y convierte la imagen a RGBA de 8 bits:

```java
TextureData texture = ImageLoader.load(inputStream);
int width = texture.width();
int height = texture.height();
```

- **Volteo vertical**: la fila 0 de `TextureData` es la parte inferior de la
  imagen. Así las UV de OpenGL y de la mayoría de los OBJ funcionan sin tocar el
  shader.
- **Alfa**: se conserva. El shader hace *alpha cutout*: descarta píxeles con
  alfa menor que 0.5.
- **Sin sRGB**: la textura se sube como `GL_RGBA8` y la iluminación se calcula
  directamente. No es color físicamente exacto, pero es simple y consistente.
- **Formatos**: PNG, JPEG, GIF y BMP; el que detecte `ImageIO`.
- **Sin dependencias**: `ImageIO` viene con el JDK. En un runtime `jlink` hay
  que incluir el módulo `java.desktop`.

`TextureData.solid(w, h, color)` crea una textura de color, útil para pruebas o
para el material sin textura.

## 5. `Texture`: GPU

```java
Texture texture = new Texture(textureData);
texture.bind(0);
texture.close();
```

Características:

- `GL_RGBA8`, `GL_UNSIGNED_BYTE`.
- Mipmaps con `glGenerateMipmap`.
- Filtro `GL_LINEAR_MIPMAP_LINEAR` / `GL_LINEAR`.
- `GL_REPEAT` en S y T.
- `glPixelStorei(GL_UNPACK_ALIGNMENT, 1)`.
- Una textura blanca 1×1 se usa como respaldo para modelos sin textura; el shader
  siempre muestrea y no necesita ramas.

## 6. `Model` y `MeshRenderer`

```java
public record Model(MeshData mesh, TextureData texture) {
    public static final Model CUBE = new Model(MeshData.cube(), null);
}

public record MeshRenderer(Model model, Vec3 tint) {
    public MeshRenderer(Vec3 color) { this(Model.CUBE, color); }
}
```

- Un `Model` se comparte entre entidades; el renderer sube una sola malla y una
  sola textura por identidad.
- `tint` multiplica el color de la textura o el color del cubo.
- El constructor `MeshRenderer(Vec3)` mantiene la API anterior: cubo unitario
  con ese color.
- Para un modelo texturizado:

```java
Entity entity = world.create();
world.add(entity, new Transform(new Vec3(0, 1, 0)));
world.add(entity, new MeshRenderer(crateModel, Vec3.ONE));
```

## 7. `Assets`: carga y caché

```java
Assets assets = new Assets(); // classpath
Model crate = assets.model("assets/models/crate.obj", "assets/textures/checker.png");
```

- Los recursos viven bajo `src/main/resources/`; la ruta lógica usa `/`.
- `mesh(path)` y `texture(path)` cachean por ruta normalizada.
- `model(meshPath, texturePath)` cachea por la pareja de rutas.
- Si falta un recurso o el formato es inválido, lanza `AssetException` con la
  ruta y la causa.
- `Assets` no toca OpenGL: es seguro cargar modelos antes de `engine.run()`.

### Desde una carpeta del disco

```java
Assets assets = new Assets(new FileAssetSource(Path.of("mis-assets")));
Model crate = assets.model("models/crate.obj", "textures/checker.png");
```

`FileAssetSource` rechaza rutas que intenten salir de la carpeta raíz con `..`.
No hay un flag `--assets` en esta versión; se elige en código.

### Errores típicos

| Mensaje | Causa |
|---|---|
| `No se encontró el recurso de classpath` | Falta el archivo bajo `resources` o la ruta está mal |
| `No se pudo interpretar el OBJ` | Cara con índice fuera de rango, sin caras, formato inválido |
| `El archivo no es una imagen soportada` | Extensión/contenido no reconocido por `ImageIO` |
| `no tiene coordenadas UV` | El OBJ no tiene `vt` y se le pasó textura |

## 8. Renderer: precarga y caché

`Renderer3D` mantiene:

```java
IdentityHashMap<MeshData, Mesh> meshes;
IdentityHashMap<TextureData, Texture> textures;
```

- En `onStart`, después de compilar el shader y crear la textura blanca,
  **precarga** los modelos que ya están en el `World`. Así el primer frame no
  paga la subida de todos los recursos.
- Si una entidad con un modelo nuevo aparece en caliente, el modelo se sube la
  primera vez que se dibuja.
- En `onStop` cierra todas las mallas, texturas y la blanca antes de que
  `WindowModule` cierre el contexto.
- El renderer está solo en la prioridad 1000: toda la carga GPU ocurre en el
  hilo del bucle, con el contexto OpenGL activo.

El shader usa:

- atributo `0`: posición;
- atributo `1`: normal;
- atributo `2`: UV;
- `uTexture`: sampler de la textura;
- `uTint`: color multiplicativo;
- `uLightDirection`: luz direccional de la demo.

## 9. Añadir un asset a la demo

1. Copia el modelo a `demo/src/main/resources/assets/models/` y la textura a
   `demo/src/main/resources/assets/textures/`.
2. Carga el modelo:

   ```java
   Model modelo = new Assets().model(
           "assets/models/mi-modelo.obj",
           "assets/textures/mi-textura.png");
   ```

3. Añade la entidad:

   ```java
   Entity entity = world.create();
   world.add(entity, new Transform(new Vec3(0, 0, 0)));
   world.add(entity, new MeshRenderer(modelo, Vec3.ONE));
   ```

4. Si tiene UVs correctas, la textura se verá. Si no, revisa que el OBJ tenga
   `vt` y que las caras usen `v/vt` o `v/vt/vn`.

## 10. Tests

La carga se prueba sin OpenGL:

- `ObjLoaderTest`: triángulo, quad, índices negativos, deduplicación, normales
  calculadas, errores con línea y cubo unitario.
- `ImageLoaderTest`: PNG generado en memoria, dimensiones, RGBA, alfa y volteo
  vertical.
- `MeshRendererTest`: constructor de compatibilidad, tinte y textura.
- `DemoAssetsTest`: carga el crate y el checker reales desde el classpath,
  comprueba caché y error de recurso inexistente.

La subida a GPU se verifica con la demo con ventana; la suite por defecto es
headless.

## 11. Límites y siguientes pasos

- Solo OBJ; no glTF, FBX ni `.mtl`.
- Sin materiales PBR: color/tinte y una textura difusa.
- Sin animación esquelética.
- Sin instancing: un draw call por entidad.
- Sin carga asíncrona; la carga pesada ocurre al arrancar.
- Sin sRGB ni sombras.
- La caché no libera modelos que dejan de usarse hasta `onStop`; para una demo
  es suficiente. Un juego grande necesitaría refcounts o un asset manager con
  ciclo de vida por escena.
