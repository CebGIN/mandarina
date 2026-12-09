# Servicios

Los módulos no se conocen entre sí. Lo que comparten se registra como un
servicio tipado: una interfaz (o clase) y una implementación.

## 1. La API

```java
public final class EngineServices {
    <T> void register(Class<T> type, T implementation);
    <T> T require(Class<T> type);
    <T> T require(Class<T> type, String requestedBy);
    <T> Optional<T> find(Class<T> type);
    Set<Class<?>> available();
    boolean contains(Class<?> type);
}
```

- `register` falla si ya hay un servicio para ese tipo. No hay reemplazo
  silencioso.
- `require` falla con `MissingServiceException` si no existe. El mensaje incluye
  el tipo pedido, quién lo pidió y los servicios disponibles.
- `find` es la variante opcional para dependencias realmente opcionales.

## 2. Servicios que registra el motor

| Tipo | Implementación | Para qué |
|---|---|---|
| `EngineControl` | El propio `Engine` | Pausa, escala, paso, apagado, altas/bajas |
| `World` | `mandarina.ecs.World` | Entidades y componentes |
| `Metrics` | `mandarina.core.Metrics` | Tiempos y contadores |
| `EngineConfig` | La configuración resuelta | Leer valores efectivos |

```java
@Override
public void onStart(EngineServices services) {
    World world = services.require(World.class, "mi-sistema");
    EngineControl control = services.require(EngineControl.class, "mi-sistema");
}
```

## 3. Registrar servicios de la aplicación

Los servicios de la aplicación se registran antes de instalar las piezas que los
necesitan, y siempre antes de arrancar:

```java
Engine engine = new Engine(config);

Camera camera = new Camera();
engine.services().register(Camera.class, camera);

engine.install(new InputModule(InputMap.builder().bind("jump", Key.SPACE).build()));
engine.install(new OrbitCameraController());
engine.install(new Renderer3D());
```

`Camera` es un servicio porque lo usan dos piezas (controlador y renderer) sin
que una dependa de la otra. `Input` también se publica como servicio, pero lo
crea `InputModule` en su `onStart`.

## 4. Servicios creados durante `onStart`

Un módulo puede registrar un servicio en su `onStart`, siempre que las piezas que
lo consumen arranquen después. El orden de arranque es por prioridad:

```java
@EngineModule(id = "window", priority = 0, autoInstall = false)
public final class WindowModule implements FreeStep {
    @Override
    public void onStart(EngineServices services) {
        Window window = new Window(...);
        services.register(Window.class, window);
    }
}
```

El renderer (prioridad 1000) pide `Window` en su `onStart` y lo encuentra porque
la ventana ya arrancó. Si cambias las prioridades, cambia el orden de arranque:
es una dependencia real, no un detalle.

## 5. `EngineControl`

```java
public interface EngineControl {
    void requestShutdown();
    boolean isPaused();
    void pause();
    void resume();
    default void togglePause();
    void timeScale(double scale);
    double timeScale();
    void stepOnce();
    void add(Module module);
    boolean remove(String id);
    boolean hasModule(String id);
}
```

Es la superficie de control que un módulo puede usar sin recibir una referencia
al `Engine`. `Renderer3D` no la necesita; `WindowModule` la usa para pedir el
apagado cuando se cierra la ventana, y `DemoControls` para pausar, cambiar la
escala y añadir/quitar sistemas.

## 6. Por qué no un `EngineContext` global

La versión anterior tenía un `Map<Class<?>, Object>` compartido. Los problemas:

- `get` podía devolver `null` sin decir quién lo pidió.
- Cualquiera podía escribir cualquier clave, sin contrato.
- El orden de arranque y las dependencias quedaban implícitos.

`EngineServices` mantiene el desacoplamiento, pero:

- el tipo es la clave y la implementación se registra explícitamente;
- no hay `null` silencioso: `require` falla con contexto;
- los servicios disponibles se pueden listar para diagnosticar;
- la aplicación decide qué existe y en qué orden se registra.

Para módulos con dependencias obligatorias, la alternativa recomendada es el
constructor y la instalación manual:

```java
engine.install(new Physics(engine.world(), fixedStep));
```

El registro de servicios es para dependencias compartidas entre piezas que no
quieren conocerse, no un sustituto de la composición explícita.

## 7. Errores típicos

| Mensaje | Causa | Solución |
|---|---|---|
| `No hay servicio registrado para X` | Nadie llamó a `register` | Registrar antes de arrancar |
| `Ya hay un servicio registrado para X` | Doble registro | Registrar una sola vez |
| `No implementa X` | La implementación no es del tipo | Corregir el tipo o la clase |
| `requestedBy` en el mensaje | El módulo indicó su id | Usar ese id para encontrar el orden |

El mensaje de `MissingServiceException` es la herramienta principal: enumera los
servicios que sí existen, que suele ser suficiente para ver el que falta.
