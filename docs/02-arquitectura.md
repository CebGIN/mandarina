# Arquitectura

## Módulos de Gradle

```mermaid
graph TD
    demo[demo] --> engine[engine]
    demo --> render[render]
    demo -. annotationProcessor .-> processor[processor]
    render --> engine
    collision[collision] --> engine
    processor --> engine
```

| Módulo | Contenido | Depende de |
|---|---|---|
| `engine` | Bucle, ECS, matemática, servicios, configuración, logging | Solo el JDK |
| `processor` | `@EngineModule` se lee desde `engine`; genera el registro | `engine` |
| `render` | LWJGL/GLFW/OpenGL, ventana, entrada por acciones, cámara, cubos, sprites, UI, layout y overlay | `engine` |
| `collision` | AABB/OBB, raycast, triggers y `moveAndSlide` | `engine` |
| `demo` | Escena, sistemas y controles | `engine`, `render`, procesador |

La dirección es deliberada: el núcleo no conoce OpenGL y el render no conoce la
demo. Puedes usar `engine` en un servidor headless, en un proyecto de consola o
en una práctica sin ventana. `render` es una pieza opcional que se instala como
cualquier otra.

## El motor y la aplicación

El motor no descubre la aplicación. La aplicación construye el motor, registra
sus servicios, instala sus piezas y llama a `run()`:

```java
Engine engine = new Engine(config);
engine.services().register(Camera.class, camera);
engine.install(new WindowModule(...));
engine.install(new InputModule(inputMap));
engine.install(new OrbitCameraController());
engine.install(new UiModule());
engine.install(new Renderer3D());
MandarinaRegistry.install(engine);
engine.run();
```

Ese orden es visible en `demo/DemoMain.java`. No hay un `main` mágico que lea
anotaciones del classpath: el registro generado se llama a mano.

## Piezas del bucle

| Concepto | Interfaz | Qué hace |
|---|---|---|
| Módulo | `Module` | Ciclo de vida común: `onStart`, `onStop` |
| Módulo de paso fijo | `FixedStep` | Simulación, `deltaSeconds` constante |
| Módulo libre | `FreeStep` | Una llamada por frame, delta real |
| Sistema ECS | `EntitySystem` | Paso fijo con acceso al `World` |
| Servicio | `EngineServices` | Dependencia tipada entre piezas |
| Estado | `World` | Entidades y componentes |

## Una sola lista

No hay un bucle para el motor y otro para el juego. Todos los módulos y sistemas
viven en la misma lista ordenada por prioridad. Eso hace que añadir, quitar o
reordenar una pieza sea la misma operación en todos los casos:

```java
engine.install(new OrbitSystem());       // antes de arrancar
engine.add(new SpinSystem());            // en caliente
engine.remove("spin");                   // en caliente
```

El motor reconstruye los *tiers* (grupos de igual prioridad) cuando cambia la
lista. Los cambios en caliente se aplican al principio del siguiente frame.

## Qué no es Mandarina

- No es un motor comercial con editor, carga de modelos, física o audio.
- No es un ECS de arquetipos; usa un mapa por tipo de componente, priorizando
  claridad sobre rendimiento extremo.
- No es un framework de inyección de dependencias; los servicios son un registro
  explícito y pequeño.
- No recarga clases en caliente. Añade y quita instancias, que es lo que se
  necesita para intercambiar sistemas sin reiniciar.
- No oculta el orden: `--list`, las métricas y los logs muestran qué hay
  instalado y en qué prioridad.

## Flujo de un frame

```mermaid
sequenceDiagram
    participant L as Bucle
    participant M as Módulos fijos
    participant F as Módulos libres
    L->>L: aplicar altas/bajas pendientes
    L->>L: acumular tiempo escalado
    L->>M: N pasos fijos, por prioridad
    L->>F: una llamada por frame, por prioridad
    L->>L: métricas y siguiente frame
```

El render está en un tier libre de prioridad 1000: corre después de la
simulación y de la cámara, una sola vez por frame, en el hilo del bucle.
