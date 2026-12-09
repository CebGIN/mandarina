# El bucle

El bucle es la pieza central de Mandarina. Este capítulo describe su contrato
exacto: cómo avanza el tiempo, en qué orden se ejecutan las piezas, cuándo se
paralelizan y qué garantiza el motor.

## 1. Dos cadencias

Cada módulo declara una cadencia implementando una interfaz:

| Interfaz | Cadencia | `deltaSeconds` | Llamadas por frame |
|---|---|---|---|
| `FixedStep` | Paso fijo | Siempre `fixedStepSeconds` | `floor(acumulado / paso)`, acotado |
| `FreeStep` | Libre | Tiempo real del frame | Exactamente una |
| `EntitySystem` | Paso fijo | Siempre `fixedStepSeconds` | Como `FixedStep`, con `World` |

La simulación usa paso fijo para ser reproducible. El render, la entrada, las
animaciones visuales y las métricas usan cadencia libre para no quedar atados a
la frecuencia de simulación.

Un módulo **no puede** ser `FixedStep` y `FreeStep` a la vez. Tampoco puede no
implementar ninguna cadencia: el motor lo rechaza al instalar.

## 2. El frame, paso a paso

```text
frameDelta = tiempo real desde el frame anterior
acumulado += frameDelta * timeScale        (0 si está en pausa)
steps = floor(acumulado / fixedStep)
si steps > maxCatchUpSteps:
    steps = maxCatchUpSteps
    acumulado = 0
    avisar una vez
acumulado -= steps * fixedStep
alpha = acumulado / fixedStep

por cada tier en orden de prioridad:
    si es fijo:  ejecutar el tier `steps` veces
    si es libre: ejecutar el tier una vez

frame++
```

`alpha` queda en `[0, 1)` y es la fracción del siguiente paso ya acumulada. El
motor la expone en `StepContext` y `FrameContext` para que un renderer pueda
interpolar. La interpolación es opt-in: se instala `InterpolationSystem`, que
guarda `PreviousTransform`; **el motor no interpola por su cuenta**.

### Ejemplo numérico

Con `fixedStep = 0.1`:

| Frame | Delta | Acumulado tras sumar | Pasos | Acumulado final | Alpha |
|---|---|---|---|---|---|
| 1 | 0.25 | 0.25 | 2 | 0.05 | 0.5 |
| 2 | 0.05 | 0.10 | 1 | 0.00 | 0.0 |
| 3 | 0.04 | 0.04 | 0 | 0.04 | 0.4 |

### Tope de recuperación

`maxCatchUpSteps` (8 por defecto) evita que un frame largo (una pausa del
depurador, una carga de disco, un GC) intente simular todo el tiempo de golpe.
El excedente se descarta y se avisa una sola vez por ejecución. Un juego que
descarta tiempo repetidamente ya no está simulando la misma partida.

## 3. Orden y prioridades

La lista se ordena por `priority` ascendente: **menor primero**. Las piezas con
la misma prioridad forman un *tier*.

- Entre tiers distintos el orden es estricto.
- Dentro de un tier las piezas son elegibles para ejecutarse en paralelo.
- Un tier **no puede mezclar** `FixedStep` y `FreeStep`: el motor lo rechaza con
  un `ConfigurationException` que nombra las piezas culpables. "Misma prioridad"
  tendría dos significados y el orden dejaría de ser predecible.

### La regla del tier de una sola pieza

Si un tier tiene **una sola** pieza, se ejecuta en el hilo del bucle. Si tiene
dos o más, se reparte entre workers y el bucle espera a que termine todo el tier
antes de pasar al siguiente.

Esa regla resuelve OpenGL sin casos especiales: el renderer va solo en la
prioridad 1000, así que corre en el hilo principal. Si mañana añades otro módulo
a esa prioridad, el motor lo paralelizará y el renderer dejará de tener su
contexto GL en el hilo correcto: es una decisión del autor, no una excepción
escondida.

```java
// El render está solo en su tier: hilo del bucle.
@EngineModule(id = "render", priority = 1000, autoInstall = false)
public final class Renderer3D implements FreeStep { ... }
```

### Paralelismo y datos compartidos

El motor puede garantizar que dos piezas del mismo tier empiezan y terminan
juntas; no puede saber qué datos tocan. Dos sistemas del mismo tier que escriben
las mismas entidades es una carrera. Las opciones son:

1. Darles prioridades distintas (orden estricto).
2. Sincronizar por cuenta propia.
3. No compartir estado mutable.

El `World` no es seguro entre hilos. Es el mismo contrato del bucle aplicado a
los datos, y está documentado en [ECS](05-ecs.md).

## 4. Pausa, escala de tiempo y paso manual

```java
EngineControl control = services.require(EngineControl.class, "mi-modulo");

control.pause();          // los fijos dejan de avanzar; los libres siguen
control.resume();
control.togglePause();
control.timeScale(0.5);   // simulación a mitad de velocidad
control.stepOnce();       // un paso fijo exacto en el próximo frame
```

- **Pausa**: no se acumula tiempo de simulación. Los módulos libres siguen
  corriendo, así que la ventana responde y el render dibuja el último estado.
- **Escala**: se aplica al tiempo acumulado, no al delta que reciben los libres
  (que sigue siendo el real). `0` congela la simulación sin marcarla como
  pausada; `pause()` es la opción clara.
- **Paso manual**: si está en pausa, el siguiente frame ejecuta exactamente un
  paso fijo. Si no está en pausa, no añade nada.
- **`--frames N`** cuenta frames, no pasos. Un frame en pausa sigue contando.

## 5. Altas y bajas en caliente

```java
control.add(new SpinSystem());   // alta
control.remove("spin");          // baja
control.hasModule("spin");
```

- Se encolan y se aplican **al principio del siguiente frame**, nunca en medio
  de una actualización.
- El alta llama a `onStart` y la pieza puede ejecutarse en ese mismo frame.
- La baja llama a `onStop` y la pieza deja de ejecutarse.
- `add` valida id duplicado, anotación, cadencia y mezcla de tiers en ese
  momento; si algo falla, la pieza no queda a medias.
- No se recargan clases: se intercambian instancias. Para volver a añadir una
  pieza quitada, crea una instancia nueva.

## 6. Ciclo de vida

```text
install/add → onStart (prioridad ascendente)
frame a frame → onFixedStep / onFrame
remove/stop → onStop (prioridad descendente)
```

- `onStart` recibe `EngineServices`; es el lugar para pedir dependencias y abrir
  recursos.
- `onStop` se llama aunque el módulo haya fallado durante una actualización: es
  su única oportunidad de liberar.
- `onStop` se ejecuta en orden inverso al de `onStart`, para que un consumidor
  se apague antes que su dueño. La ventana se cierra después del renderer.
- `stop()` es idempotente y espera a que termine el frame en curso.

## 7. Errores

- Un módulo que lanza una `Exception` en una actualización se registra en el log
  con su id y **queda desactivado** para el resto de la ejecución. El resto de
  módulos sigue. El motor no permite que un fallo se repita 60 veces por
  segundo.
- Un `Error` no se captura: sale del bucle, pero `run()` llama a `stop()` en un
  `finally`, así que todos los módulos reciben su `onStop`.
- Un fallo en `onStart` desactiva ese módulo y deja arrancar al resto.
- Una pieza puede pedir el apagado con `control.requestShutdown()`; el frame
  actual termina y luego se ejecuta `onStop`.

## 8. `tick` y `run`

| Método | Reloj | Uso |
|---|---|---|
| `engine.tick(dt)` | El `dt` que le pasas | Tests deterministas, bucles propios, herramientas |
| `engine.run()` | `System.nanoTime()` | Aplicación normal; bloquea |
| `engine.run(maxFrames)` | `System.nanoTime()` | Igual con límite explícito |

`tick` arranca el motor si hace falta. `run` usa `EngineConfig.targetHz()` para
marcar el ritmo (`0` = sin límite propio) y `frameLimit()` para terminar solo.
Si ningún módulo se ejecutó en un frame no marcado, el bucle cede la CPU 1 ms
para no girar en vacío.

## 9. Métricas

```java
Metrics.Snapshot snapshot = engine.metrics().snapshot();
```

Incluye frames totales, pasos, último frame en milisegundos, FPS, alpha, último
número de pasos, pausa y una muestra por módulo con llamadas, fallos, último
tiempo, media y máximo.

La medición de tiempos se puede desactivar con `--no-metrics`; los contadores de
llamadas y fallos se mantienen porque son baratos.

## 10. Invariantes que los tests protegen

| Invariante | Test |
|---|---|
| Un paso fijo recibe siempre el mismo `dt` | `EngineLoopTest.fixedStepRunsExactStepsAndDt` |
| El resto del tiempo se arrastra como `alpha` | `EngineLoopTest.alphaCarriesTheRemainder` |
| El excedente se descarta y no se acumula | `EngineLoopTest.maxCatchUpDropsSurplusAndWarnsOnce` |
| Un tier con una pieza corre en el hilo del bucle | `EngineLoopTest.singleModuleTierRunsOnLoopThread` |
| Un tier con dos piezas corre en paralelo | `EngineLoopTest.samePriorityTierRunsInParallel` |
| Un tier no mezcla cadencias | `EngineLoopTest.mixedCadenceAtSamePriorityIsRejected` |
| La pausa no avanza la simulación | `EngineLoopTest.pauseStopsSimulationButNotFreeModules` |
| Las altas/bajas se aplican en frontera | `EngineLoopTest.hotAddAndRemoveApplyAtFrameBoundary` |
| Un módulo que falla se desactiva | `EngineLoopTest.failingModuleIsDisabledButOthersKeepRunning` |
