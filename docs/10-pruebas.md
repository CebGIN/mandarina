# Pruebas

## 1. Comandos

```bash
./gradlew test                                  # toda la suite
./gradlew :engine:test                          # solo el núcleo
./gradlew :demo:test                            # registro generado y demo
./gradlew test --tests 'mandarina.core.EngineLoopTest'
./gradlew test --tests '*fixedStep*'
```

Un test filtrado sobrescribe los resultados de la tarea; para citar totales, corre
la suite completa.

## 2. Dónde están

| Ruta | Qué cubre |
|---|---|
| `engine/src/test/java/mandarina/core/EngineLoopTest.java` | Orden, cadencias, pausa, paralelismo, altas/bajas, errores, métricas |
| `engine/src/test/java/mandarina/core/CommandLineTest.java` | Flags, valores inválidos, switches |
| `engine/src/test/java/mandarina/ecs/WorldTest.java` | Entidades, generaciones, componentes, consultas |
| `engine/src/test/java/mandarina/math/Mat4Test.java` | Vectores, matrices, transformaciones |
| `engine/src/test/java/mandarina/math/Mat4InverseTest.java` | Inversa, traspuesta y normales |
| `engine/src/test/java/mandarina/ecs/WorldMatricesTest.java` | Precedencia MatrixTransform/Transform |
| `engine/src/test/java/mandarina/ecs/InterpolationSystemTest.java` | Instantáneas de Transform e interpolación |
| `engine/src/test/java/mandarina/math/TransformTest.java` | Copia e interpolación de transformaciones |
| `engine/src/test/java/mandarina/math/Mat4BasisTest.java` | Construcción de matrices por columnas |
| `collision/src/test/java/mandarina/collision/CollisionWorldTest.java` | Raycast, OBB, movimiento, capas y triggers |
| `collision/src/test/java/mandarina/collision/CollisionModuleTest.java` | Registro del servicio de colisión |
| `render/src/test/java/mandarina/render/ObjLoaderTest.java` | OBJ, triangulación, UV, normales, errores |
| `render/src/test/java/mandarina/render/ImageLoaderTest.java` | PNG, RGBA, alfa y volteo vertical |
| `render/src/test/java/mandarina/render/MeshRendererTest.java` | Modelo, tinte y compatibilidad |
| `render/src/test/java/mandarina/render/CameraTest.java` | Cámara genérica, vista, proyección y validaciones |
| `render/src/test/java/mandarina/render/OrbitCameraControllerTest.java` | Órbita, zoom, habilitación e input sin abrir ventana |
| `render/src/test/java/mandarina/render/FirstPersonCameraControllerTest.java` | Mirada, pitch, desplazamiento y pausa |
| `render/src/test/java/mandarina/render/MeshDataTest.java` | Quad unitario y límites |
| `render/src/test/java/mandarina/render/SpriteTest.java` | Validación y copias de sprites |
| `render/src/test/java/mandarina/render/SpriteGeometryTest.java` | Billboards, modo cilíndrico y modo fijo |
| `render/src/test/java/mandarina/render/SpriteAnimationTest.java` | Fotogramas, bucle, fin y reinicio |
| `render/src/test/java/mandarina/render/SpriteAnimationSystemTest.java` | Actualización de la textura por paso fijo |
| `render/src/test/java/mandarina/render/SpritePassOrderTest.java` | Orden por capa y distancia |
| `render/src/test/java/mandarina/render/UiTest.java` | Órdenes, capas, copias y validaciones de UI |
| `render/src/test/java/mandarina/render/UiModuleTest.java` | Registro del servicio y limpieza por frame |
| `render/src/test/java/mandarina/render/AnchorMathTest.java` | Resolución de anclas y offsets |
| `render/src/test/java/mandarina/render/UiInteractionTest.java` | Hover, clic, foco, teclado, modal y widgets |
| `render/src/test/java/mandarina/render/UiLayoutTest.java` | Paneles, columnas, filas, fill, alineación y anidamiento |
| `render/src/test/java/mandarina/render/UiRectTest.java` | Bordes, contains, inset y validaciones |
| `render/src/test/java/mandarina/render/BitmapFontTest.java` | Métricas de la fuente 5x7 |
| `render/src/test/java/mandarina/input/InputMapTest.java` | Acciones, teclas, botones e inmutabilidad |
| `render/src/test/java/mandarina/input/InputTest.java` | Acciones, ejes, pulsaciones y captura de cursor |
| `render/src/test/java/mandarina/input/KeyTest.java` | Códigos de teclas y botones sin duplicados |
| `demo/src/test/java/demo/DemoRegistryTest.java` | El procesador generó el registro y se instala |
| `demo/src/test/java/demo/DemoAssetsTest.java` | Crate/checker del classpath, caché y errores |
| `demo/src/test/java/demo/OrbitSystemTest.java` | Integración ECS + bucle con un sistema real |
| `demo/src/test/java/demo/DemoCameraModeTest.java` | Alternancia orbital/primera persona y captura de cursor |

## 3. Tests deterministas

El test del bucle no usa el reloj real. Llama a `tick` con un delta explícito:

```java
Engine engine = new Engine(EngineConfig.builder().fixedStep(0.1).build());
engine.install(new FixedA());
FrameReport report = engine.tick(0.25);

assertEquals(2, report.steps());
assertEquals(0.5, report.alpha(), 1e-9);
```

Así las aserciones son exactas. No se mide el tiempo de pared salvo en tests de
`run()`, y en ese caso solo con cotas inferiores holgadas.

## 4. Fixtures

`EngineLoopTest` define módulos pequeños con una base común:

```java
static class FixedBase implements FixedStep {
    final List<Double> dts = new ArrayList<>();
    final Set<Long> threads = ConcurrentHashMap.newKeySet();
    boolean fail;
    // ...
}

@EngineModule(id = "a", priority = 10, autoInstall = false)
static final class FixedA extends FixedBase { ... }
```

`Recorder` guarda eventos (`start:A`, `update:A`, `stop:A`) para comprobar orden
sin depender de la salida por consola.

## 5. Paralelismo

El test de un tier con dos módulos usa una `CyclicBarrier`:

```java
CyclicBarrier barrier = new CyclicBarrier(2);
a.barrier = barrier;
b.barrier = barrier;
engine.tick(0.1);
assertFalse(a.timedOut || b.timedOut);
```

Si el tier se ejecutara secuencialmente, el primero agotaría el tiempo y el test
fallaría. Además se comprueba que los hilos no son el del bucle.

## 6. Errores

Un módulo que falla se prueba con `fail = true`; se verifica que:

- se intentó una sola vez;
- el otro módulo siguió ejecutándose;
- la métrica de fallos es 1;
- `onStop` se llamó al apagar.

La salida de error se puede capturar con `EngineLog.redirect(...)` si el test
necesita afirmar sobre el log.

## 7. Procesador de anotaciones

`DemoRegistryTest` llama al `MandarinaRegistry` generado y comprueba que instaló
`orbit`. Es una prueba de integración: si el procesador no genera el código, el
test de demo no compila. El registro se genera con:

```groovy
options.compilerArgs += ['-Amandarina.registryPackage=demo.registry']
```

## 8. OpenGL y assets

Los tests del núcleo y de los cargadores no abren ventana. La entrada se prueba
con `FakeInputSource`, que implementa `InputSource` en memoria; la cámara y su
controlador se prueban con `Engine.tick(...)`, sin GLFW. Los sprites se prueban
por separado: geometría de billboard, orden de capas y animación no necesitan
contexto gráfico. La UI también se prueba sin GL: las órdenes, las anclas, el layout, la
interacción, el foco y las métricas de la fuente son cálculo puro. El render se
verifica manualmente con:

```bash
./gradlew :demo:run --args='--frames 120'
```

La carga de OBJ/PNG se prueba en `ObjLoaderTest`, `ImageLoaderTest` y
`DemoAssetsTest`, que no necesitan contexto gráfico. En un entorno sin pantalla,
usa `--headless` para el bucle y deja el render para una máquina con servidor
gráfico. La demo con ventana no forma parte de `test` para que la suite sea
estable en CI y en SSH.

## 9. Cómo escribir un test nuevo

1. Prefiere `tick(dt)` a `run()`; es determinista.
2. Crea un módulo fixture con una anotación única.
3. Limpia el estado compartido en `@BeforeEach`.
4. Comprueba que el test puede fallar: rompe a propósito la condición que
   protege y mira si se pone rojo.
5. Si el test mide tiempo, usa cotas inferiores holgadas; el reloj del sistema
   solo puede ir hacia arriba.
6. Si el test abre GL, etiquétalo o sepáralo; la suite por defecto debe correr
   sin pantalla.

## 10. Lo que la suite no cubre

- Rendimiento a gran escala.
- Carreras entre sistemas del mismo tier (el motor no las detecta).
- Recarga de clases en caliente (no implementada).
- Plataformas distintas de Linux/Windows.
- Calidad visual del render más allá de que arranque y cierre.
