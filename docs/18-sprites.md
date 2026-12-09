# Sprites y billboards

Un sprite es un quad texturizado que se dibuja dentro del mundo 3D. Sirve para
contenido que no tiene geometría propia: enemigos, objetos, partículas,
decoración o marcadores. No conoce ningún juego concreto.

## 1. Componentes

### `Sprite`

```java
record Sprite(TextureData texture, float width, float height,
              Vec3 tint, int layer, BillboardMode mode)

Sprite(TextureData texture, float width, float height)
Sprite withTexture(TextureData texture)
Sprite withTint(Vec3 tint)
Sprite withLayer(int layer)
Sprite withMode(BillboardMode mode)
```

- La entidad necesita un componente espacial (`MatrixTransform` o `Transform`)
  que aporte la posición.
- `width` y `height` están en unidades de mundo; el quad se centra en la
  posición.
- `tint` multiplica el color de la textura.
- `layer` decide el orden: las capas mayores se dibujan después.
- La textura puede compartirse entre muchas entidades; el renderer la sube una
  vez.

### `BillboardMode`

| Modo | Comportamiento |
|---|---|
| `FACING_CAMERA` | Mira siempre a la cámara, incluida la inclinación vertical |
| `CYLINDRICAL` | Gira solo sobre Y; permanece vertical |
| `FIXED` | Usa la rotación y escala de la transformación de la entidad |

En `FACING_CAMERA` y `CYLINDRICAL` se ignora la rotación del `Transform`; la
posición sí se respeta. En `FIXED` se usa la matriz completa.

## 2. Uso básico

```java
Entity entity = world.create();
world.add(entity, new Transform(new Vec3(0, 2, -5)));
world.add(entity, new Sprite(checkerTexture, 1.5f, 1.5f));
```

Para que no se vea afectado por la luz direccional, el pase de sprites usa su
propio shader sin iluminación. El canal alfa de la textura se respeta.

### Capas

```java
world.add(entity, new Sprite(glowTexture, 2, 2, Vec3.ONE, 1,
        BillboardMode.FACING_CAMERA));
```

Dentro de la misma capa, el renderer dibuja primero los sprites más lejanos y
después los cercanos. Eso permite mezclar transparencias de forma razonable sin
ordenar todo el mundo.

## 3. Animación

`SpriteAnimation` guarda una lista de fotogramas y su estado:

```java
List<TextureData> frames = List.of(frame0, frame1, frame2, frame3);

Entity entity = world.create();
world.add(entity, new Transform(new Vec3(0, 1, -4)));
world.add(entity, new Sprite(frames.get(0), 1.2f, 1.2f));
world.add(entity, new SpriteAnimation(frames, 8f, true));
```

El sistema que la avanza es opt-in:

```java
engine.install(new SpriteAnimationSystem());
```

- Va en prioridad 30, después de la lógica de movimiento.
- Avanza con el delta fijo, así que la animación es determinista.
- Si el fotograma no cambia, no reemplaza el componente `Sprite`.
- `loop = false` se detiene en el último fotograma.
- Cada entidad necesita su propia `SpriteAnimation`; la lista de fotogramas se
  puede compartir.

## 4. Cómo se dibuja

`Renderer3D` dibuja en este orden:

1. mallas opacas (`MeshRenderer`),
2. sprites (`SpritePass`),
3. overlay de métricas.

El pase de sprites:

- usa un quad unitario compartido;
- activa mezcla alfa;
- hace test de profundidad pero no escribe en el buffer de profundidad;
- ordena por capa y distancia;
- restaura el estado de OpenGL al terminar.

No es un módulo del bucle: vive dentro del renderer para no tener dos pases
compitiendo por el swap de buffers.

## 5. Demo

La demo crea:

- ocho discos animados que orbitan y siempre miran a la cámara;
- un sprite cilíndrico estático con la textura del cajón, para comprobar que se
  mantiene vertical al mover la cámara.

Las texturas del disco son procedurales (`SpriteTextures`), no assets de un
juego. Así la demo no depende de contenido externo.

## 6. Límites actuales

- No hay atlas de sprites ni animación por regiones de una textura.
- No hay anclaje configurable: el quad se centra en la posición.
- No hay opacidad global por sprite; se usa el alfa de la textura y el tinte.
- No hay ordenación por eje Z del mundo; el orden es capa + distancia.
- No hay batching por textura: cada sprite es una llamada de dibujo.
- `FIXED` usa la matriz completa, incluidas escala y shear.
- Los sprites no participan en la colisión; son visuales.

Para muchos sprites, el siguiente paso sería un atlas y un buffer dinámico por
lote. No está implementado porque la demo y el curso no lo necesitan todavía.
