# ECS

Mandarina usa un ECS pragmático: entidades con generación, componentes como
datos y sistemas que iteran. No hay arquetipos ni jerarquías de herencia de
entidades.

## 1. Entidades

```java
Entity entity = world.create();
```

`Entity` es un record `(id, generation)`. El id se reutiliza cuando la entidad se
destruye, pero la generación cambia. Una referencia vieja deja de ser válida:

```java
Entity first = world.create();
world.destroy(first);
Entity second = world.create();

first.id() == second.id();              // probablemente true
first.generation() != second.generation(); // true
world.isAlive(first);                   // false
world.isAlive(second);                  // true
```

Esto evita el error clásico de seguir usando una entidad destruida que fue
reciclada por otra.

## 2. Componentes

Un componente es cualquier clase. Se indexa por el tipo que se pasa al `World`:

```java
public record Position(float x, float y, float z) {}
public record Velocity(float x, float y, float z) {}
public record Health(int current, int max) {}
```

```java
world.add(entity, new Position(0, 0, 0));
world.add(entity, new Velocity(1, 0, 0));
world.add(entity, new Health(100, 100));
```

Formas de la API:

| Método | Efecto |
|---|---|
| `add(entity, component)` | Usa `component.getClass()` como tipo |
| `add(entity, Type.class, component)` | Tipo explícito, útil para interfaces o clases base |
| `get(entity, Type.class)` | Devuelve el componente o `null` |
| `find(entity, Type.class)` | Devuelve `Optional` |
| `require(entity, Type.class)` | Falla con `MissingComponentException` |
| `has(entity, Type.class)` | Booleano |
| `remove(entity, Type.class)` | Quita y devuelve el anterior, o `null` |
| `componentCount(Type.class)` | Cuántas entidades tienen ese componente |

Un `add` sobre un componente existente lo **reemplaza**, no lo duplica.

## 3. Consultas

```java
for (Entity entity : world.query(Position.class, Velocity.class)) {
    Position position = world.require(entity, Position.class);
    Velocity velocity = world.require(entity, Velocity.class);
    world.add(entity, new Position(
            position.x() + velocity.x(),
            position.y() + velocity.y(),
            position.z() + velocity.z()
    ));
}
```

- `query()` sin tipos devuelve todas las entidades vivas.
- `query(A, B)` devuelve solo las que tienen **todos** los componentes.
- El resultado es una **instantánea inmutable** de entidades. Puedes destruir o
  modificar el mundo mientras la recorres; la lista no cambia.
- La consulta recorre todas las entidades vivas y comprueba los almacenes. Es
  O(entidades × tipos). Para miles de entidades y pocos tipos es suficiente; si
  el perfil dice otra cosa, el siguiente paso sería un índice por arquetipo.

## 4. Destruir y limpiar

```java
world.destroy(entity);   // quita todos sus componentes y libera el id
world.clear();           // vacía entidades, componentes y generaciones
```

Destruir una entidad inexistente o ya destruida no hace nada. Añadir un
componente a una entidad muerta lanza `IllegalArgumentException`, igual que
`require` sobre una entidad muerta.

## 5. Sistemas

Un sistema es un módulo de paso fijo con acceso al mundo:

```java
@EngineModule(id = "movimiento", priority = 10)
public final class MovementSystem implements EntitySystem {

    @Override
    public void onFixedStep(World world, StepContext step) {
        for (Entity entity : world.query(Position.class, Velocity.class)) {
            Position position = world.require(entity, Position.class);
            Velocity velocity = world.require(entity, Velocity.class);
            world.add(entity, new Position(
                    position.x() + velocity.x() * (float) step.deltaSeconds(),
                    position.y() + velocity.y() * (float) step.deltaSeconds(),
                    position.z() + velocity.z() * (float) step.deltaSeconds()
            ));
        }
    }
}
```

Se instalan como cualquier módulo:

```java
engine.install(new MovementSystem());
```

o se generan con el registro si tienen constructor vacío y `autoInstall = true`.

## 6. Concurrencia

`World` **no es seguro entre hilos**. Dos sistemas con la misma prioridad corren
en paralelo y no deben tocar las mismas entidades. Reglas prácticas:

- Un sistema que escribe componentes va solo en su tier.
- Varios sistemas que solo leen pueden compartir tier si nadie escribe esos
  mismos componentes.
- Para compartir estado, usa prioridades distintas (orden estricto) o
  sincronización explícita.

El motor no detecta carreras. Las métricas muestran tiempos por sistema, que es
lo que necesitas para decidir si vale la pena paralelizar.

## 7. Ejemplo completo

```java
World world = engine.world();
Entity cube = world.create();

world.add(cube, new Transform(new Vec3(0, 0, 0)));
world.add(cube, new MeshRenderer(new Vec3(0.9f, 0.5f, 0.3f)));
world.add(cube, new Orbit(3, 0.5f, 0, 0));
```

En la demo, `OrbitSystem` lee `Orbit` y actualiza `Transform`; `Renderer3D` lee
`Transform` y `MeshRenderer` para dibujar. Son dos piezas independientes que se
comunican por datos, no por referencias.

### `MatrixTransform`

Para código nuevo y para colisión, la fuente espacial canónica es
`MatrixTransform`, un componente que guarda una `Mat4` de mundo:

```java
world.add(entity, new MatrixTransform(
        Mat4.translation(new Vec3(0, 1, 0)).multiply(Mat4.rotationY(0.4f))));
```

`WorldMatrices.matrixOf(world, entity)` devuelve `MatrixTransform` si existe y,
si no, cae a `Transform.toMatrix()`. El renderer y `CollisionWorld` usan esa
misma resolución. No mezcles ambos componentes en una entidad nueva; si lo
haces, gana `MatrixTransform`.

### Interpolación de render

`InterpolationSystem` es un sistema opt-in que copia cada `Transform` a un
componente `PreviousTransform` al principio del paso fijo. El renderer puede
entonces dibujar entre el estado anterior y el actual con `alpha`:

```java
engine.install(new InterpolationSystem()); // prioridad -1000
```

Solo interpola `Transform`; `MatrixTransform` se dibuja con su matriz actual.
Los sistemas que muevan entidades deben tener prioridad mayor que `-1000`.

El renderer también entiende `Sprite` y `SpriteAnimation`, que son componentes de
datos como cualquier otro: `Sprite` describe el quad y `SpriteAnimation` guarda
el estado de sus fotogramas. Ver [Sprites y billboards](18-sprites.md).

## 8. Límites conocidos

- No hay arquetipos ni consultas incrementales.
- No hay componentes anidados ni herencia de componentes.
- No hay serialización de escenas.
- `query` devuelve una lista nueva; no es cero asignaciones.
- El `World` no tiene eventos de creación/destrucción; si los necesitas, añade
  un componente o un sistema que observe diferencias.

Estos límites son deliberados para que el ECS sea legible en un curso y no tape
el objetivo principal: el bucle y el intercambio de piezas.
