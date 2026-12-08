# Módulos y sistemas

## 1. El contrato

Todo lo que el bucle ejecuta implementa `Module`:

```java
public interface Module {
    default void onStart(EngineServices services) {}
    default void onStop() {}
}
```

La cadencia se declara con una segunda interfaz:

```java
public interface FixedStep extends Module {
    void onFixedStep(StepContext step);
}

public interface FreeStep extends Module {
    void onFrame(FrameContext frame);
}
```

Un sistema ECS es un módulo de paso fijo que recibe el mundo:

```java
public interface EntitySystem extends Module {
    void onFixedStep(World world, StepContext step);
}
```

No se puede implementar `FixedStep` y `FreeStep` a la vez. `EntitySystem` cuenta
como paso fijo; tampoco se puede combinar con `FreeStep`.

## 2. La anotación

```java
@EngineModule(
    id = "orbit",          // identidad estable, única en el motor
    priority = 10,         // menor primero
    autoInstall = true     // el procesador puede instanciarlo
)
public final class OrbitSystem implements EntitySystem { ... }
```

| Campo | Obligatorio | Significado |
|---|---|---|
| `id` | Sí | Nombre en configuración, flags, métricas y altas/bajas |
| `priority` | No (0) | Orden; igualdad = elegible para paralelo |
| `autoInstall` | No (`true`) | Si el procesador genera `new Clase()` |

La anotación no lleva frecuencia, paso fijo ni tope de recuperación. Esos son
parámetros globales del bucle (`EngineConfig`) y la cadencia se declara con la
interfaz. La versión anterior mezclaba cinco números en una anotación; esta
separación es deliberada.

## 3. Ciclo de vida

```mermaid
stateDiagram-v2
    [*] --> Instalado
    Instalado --> Iniciado: onStart
    Iniciado --> Actualizando: onFixedStep / onFrame
    Actualizando --> Actualizando: siguientes frames
    Iniciado --> Detenido: remove / stop
    Actualizando --> Detenido: remove / stop
    Detenido --> [*]
```

- `onStart(EngineServices)` se llama una vez, en orden de prioridad ascendente.
- Las actualizaciones se llaman según la cadencia.
- `onStop()` se llama una vez, en orden inverso, incluso si el módulo falló.
- Un módulo desactivado por un fallo no se vuelve a actualizar, pero sí recibe
  `onStop()` al final.

## 4. Dependencias

Un módulo pide lo que necesita por tipo:

```java
@Override
public void onStart(EngineServices services) {
    this.world = services.require(World.class, "mi-sistema");
    this.control = services.require(EngineControl.class, "mi-sistema");
}
```

No hay referencias directas entre módulos ni un `EngineContext` con `get` que
pueda devolver `null`. El motor registra:

| Servicio | Contenido |
|---|---|
| `EngineControl` | Pausa, escala, paso, apagado, altas/bajas |
| `World` | Estado ECS |
| `Metrics` | Métricas del bucle |
| `EngineConfig` | Configuración resuelta |

La aplicación registra el resto antes de arrancar:

```java
engine.services().register(Camera.class, new Camera());
```

Los módulos con dependencias de constructor se instalan a mano y no necesitan
pedirlas en `onStart`:

```java
engine.install(new Fisica(engine.world(), engine.services()));
```

## 5. Registro automático

El procesador de anotaciones genera una clase por módulo de Gradle:

```java
public final class MandarinaRegistry {
    public static void install(Engine engine) {
        engine.install(new demo.systems.OrbitSystem());
    }
}
```

Reglas para `autoInstall = true`:

- Clase pública, concreta y de nivel superior.
- Constructor público sin argumentos.
- `id` único dentro de la compilación.

Si una clase anotada incumple una regla, **falla la compilación** con un mensaje
que dice cuál es el problema. No hay un módulo invisible por estar fuera de un
prefijo: el procesador ve todas las clases anotadas del módulo de Gradle.

Para instalación manual, `autoInstall = false`. El procesador valida el id pero
no genera el `new`.

### Configurar el paquete

```groovy
tasks.withType(JavaCompile).configureEach {
    options.compilerArgs += ['-Amandarina.registryPackage=mi.juego.registry']
}
```

Sin la opción, el paquete por defecto es `mandarina.registry`. Dos módulos de
Gradle con el mismo paquete producirían dos clases con el mismo nombre; por eso
se configura uno por módulo.

## 6. Prioridades

La prioridad decide dos cosas a la vez:

1. **Orden**: menor primero, estricto entre tiers.
2. **Concurrencia**: misma prioridad = el tier puede correr en paralelo.

Recomendaciones:

| Rango | Uso típico |
|---|---|
| 0–99 | Simulación: mundo, física, lógica de juego |
| 100–499 | Animación lógica, IA, actualizaciones de estado |
| 500–899 | Entrada, cámara, UI, métricas |
| 900–999 | Preparación del frame |
| 1000+ | Render y presentación |

No es una regla del motor, solo una convención de la demo. Lo importante es que
las piezas que comparten datos no compartan tier.

## 7. Altas y bajas

```java
EngineControl control = services.require(EngineControl.class, "mi-modulo");

control.add(new SpinSystem());
control.remove("spin");
control.hasModule("spin");
```

- Se aplican en la frontera del frame.
- `add` valida la anotación, el id, la cadencia y la mezcla de tiers.
- `remove` llama a `onStop` y libera la pieza.
- No se recargan clases; se crean instancias nuevas.

La demo lo demuestra con la tecla `R`: `SpinSystem` entra y sale sin reiniciar.

## 8. Errores y diagnóstico

| Error | Causa |
|---|---|
| `no tiene @EngineModule` | Instalaste una clase sin anotación |
| `Ya hay un módulo con id` | Id duplicado en el motor |
| `no implementa FixedStep, FreeStep ni EntitySystem` | La clase no declara cadencia |
| `no puede ser de paso fijo y libre a la vez` | Implementa las dos |
| `La prioridad X mezcla módulos...` | Configuración o instalación dejó cadencias distintas en un tier |
| `No hay servicio registrado para...` | Falta `services.register(...)` antes de arrancar |
| `La configuración menciona módulos que no existen` | `--disable`/`--priority` con un id que no se instaló |

`engine.listModules()` devuelve id, prioridad, cadencia y estado; `--list` lo
imprime. Es la primera parada para saber si una pieza existe.
