# Colisión

El módulo `collision` es geometría genérica, sin OpenGL y sin reglas de juego.
Responde tres preguntas:

1. ¿Un rayo golpea algo?
2. ¿Dos cajas se solapan?
3. ¿Hasta dónde puede moverse un cuerpo sin atravesar el escenario?

No aplica gravedad, no lee input y no sabe qué es un jugador, un arma o una puerta.

## 1. AABB local + matriz = OBB en el mundo

Un `BoxCollider` declara un `Aabb` local. La matriz de la entidad lo convierte
en un `OrientedBox` en el mundo:

```java
Aabb local = Aabb.fromCenter(Vec3.ZERO, new Vec3(0.5f, 1, 0.5f));
Mat4 world = Mat4.translation(new Vec3(0, 1, 0)).multiply(Mat4.rotationY(0.5f));
OrientedBox box = OrientedBox.from(world, local);
```

- El **AABB local** es barato y estable.
- El **OBB mundial** conserva rotación y escala.
- El **AABB mundial** se calcula solo para broadphase: transforma las 8 esquinas
  y las encierra. No se usa para la respuesta.

Para matrices `T * R * S` el OBB es exacto, incluso con escala no uniforme. Con
matrices que introduzcan cizalladura (*shear*), el OBB es una aproximación; el
raycast sigue siendo exacto porque usa la inversa completa.

## 2. `MatrixTransform`

La fuente espacial canónica es un componente de matriz:

```java
Mat4 matrix = Mat4.translation(new Vec3(2, 1, 0))
        .multiply(Mat4.rotationY(0.4f))
        .multiply(Mat4.scale(new Vec3(1, 1.5f, 1)));

world.add(entity, new MatrixTransform(matrix));
world.add(entity, new BoxCollider(new Aabb(
        new Vec3(-0.5f, -0.5f, -0.5f),
        new Vec3(0.5f, 0.5f, 0.5f)
)));
```

- `Renderer3D` y `CollisionWorld` usan `MatrixTransform` si existe.
- `Transform` sigue funcionando como atajo de compatibilidad. Si una entidad
  tiene ambos, **gana `MatrixTransform`**.
- El consumidor nuevo debería usar solo `MatrixTransform`.
- No mezcles ambos componentes en una entidad nueva.

`WorldMatrices.matrixOf(world, entity)` resuelve la precedencia por ti.

## 3. `BoxCollider`

```java
public record BoxCollider(Aabb localBounds, Vec3 offset, int layer, boolean trigger)

new BoxCollider(localBounds)                 // capa 1, sólido
new BoxCollider(localBounds, layer)          // capa personalizada
new BoxCollider(localBounds, offset, layer)  // caja desplazada
collider.asTrigger()                         // copia trigger
```

- `layer` es una máscara de bits; no puede ser 0.
- Un trigger no bloquea movimiento, pero aparece en `overlaps` y `raycast`.
- El visual y la colisión son independientes: una entidad puede tener
  `MeshRenderer` y `BoxCollider`, o solo uno.

## 4. Montar el mundo

Opción A: módulo que registra el servicio y reconstruye al arrancar.

```java
engine.install(new CollisionModule());
CollisionWorld collision = engine.services().require(CollisionWorld.class, "game");
```

Opción B: construirlo a mano y registrarlo.

```java
CollisionWorld collision = new CollisionWorld(engine.world());
collision.rebuild();
engine.services().register(CollisionWorld.class, collision);
```

No hagas las dos: el registro rechaza duplicados.

Después de cargar un nivel:

```java
collision.rebuild();
```

Para una puerta o plataforma que se mueve:

```java
world.add(door, new MatrixTransform(newDoorMatrix));
collision.upsert(door);
```

Para quitarla:

```java
collision.remove(door);
```

## 5. Raycast

```java
Optional<RayHit> hit = collision.raycast(
        cameraPosition,
        lookDirection,
        100f,
        MoveSettings.ALL_LAYERS
);

if (hit.isPresent()) {
    RayHit value = hit.get();
    // value.entity(), value.distance(), value.point(), value.normal()
}
```

- El rayo se normaliza.
- Se transforma al espacio local de cada caja con la inversa de su matriz.
- Se hace slab test contra el AABB local.
- La normal local se transforma con la inversa traspuesta.
- El broadphase descarta cajas cuyo AABB mundial no toca el rayo.
- Devuelve el impacto más cercano de las capas incluidas.

Esto es la base de un hitscan: salud, daño y armas quedan en el consumidor.

## 6. Overlaps y triggers

```java
List<Entity> touching = collision.overlaps(bodyMatrix, bodyLocalAabb, mask);
```

- SAT OBB-OBB (15 ejes).
- Incluye sólidos y triggers.
- Sirve para pickups, zonas de activación, puertas y armas de área.
- No resuelve penetración; solo informa.

## 7. Movimiento

```java
MoveResult result = collision.move(
        bodyMatrix,
        bodyLocalAabb,
        new Vec3(inputX * speed * dt, gravity * dt, inputZ * speed * dt),
        MoveSettings.builder()
                .maxSubstep(0.2f)
                .stepHeight(0.35f)
                .layerMask(mask)
                .maxIterations(4)
                .build()
);
```

`inputX`/`inputZ` pueden venir de `Input.axis(...)`; ver
[Entrada y cámara](16-entrada-y-camara.md).

`CollisionWorld` resuelve:

- **subpasos** para no atravesar paredes a velocidad alta;
- **depenetración** por MTV;
- **deslizamiento** quitando la componente que entra en la superficie;
- **suelo** con normal y `grounded`;
- **escalones** opcionales hasta `stepHeight`.

No aplica gravedad ni salto. Un controlador típico hace:

```java
Vec3 delta = new Vec3(moveX, velocityY, moveZ).scale(dt);
MoveResult result = collision.move(bodyMatrix, bodyAabb, delta, settings);

if (result.grounded() && velocityY < 0) {
    velocityY = 0;
}
// el consumidor decide salto, aceleración, fricción y animación
```

`MoveResult` contiene el desplazamiento real, si terminó en el suelo, la normal
de apoyo y las entidades con las que hubo contacto.

### Límites del movimiento

- No es un motor de física: no hay fuerzas, masas ni cuerpos que se empujan.
- Un collider móvil no empuja al jugador por sí solo; el consumidor decide
  cuándo mover al jugador con `upsert` y `move`.
- No hay cápsula, rampas ni malla triangular en esta versión. Las cajas cubren
  pasillos, muros, cajas y escalones.
- A velocidades extremas, `maxSubstep` debe bajar para evitar tunneling.

## 8. Capas

```java
public static final int WORLD = 1;
public static final int PLAYER = 2;
public static final int ENEMY = 4;
public static final int TRIGGER = 8;
```

- `BoxCollider.layer` declara una capa.
- `raycast`, `overlaps` y `MoveSettings.layerMask` eligen qué capas participan.
- Un trigger en la capa `TRIGGER` no bloquea si el movimiento usa `WORLD`.

## 9. Tests

`collision/src/test/java/mandarina/collision/CollisionWorldTest.java` cubre:

- raycast con traslación y escala;
- raycast con rotación;
- overlap OBB que distingue del AABB mundial;
- suelo y `grounded`;
- pared y deslizamiento;
- escalón;
- capas;
- triggers;
- `rebuild`/`upsert`/`remove` con `MatrixTransform`.

No necesita ventana. `./gradlew :collision:test`.

## 10. Por qué no hay física aquí

Un motor de física completo requiere cuerpos rígidos, integración, contactos
persistentes, fricción, joints y resolución iterativa. Para un Doom de pasillos
y un consumidor que quiere controlar su jugador, un `moveAndSlide` de cajas es
suficiente y mucho más fácil de explicar y depurar.

Si más adelante hace falta, se puede añadir otro módulo `physics` sin tocar
`collision`: este seguirá aportando las consultas geométricas.
