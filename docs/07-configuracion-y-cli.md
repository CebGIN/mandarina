# Configuración y CLI

## 1. `EngineConfig`

La configuración se construye con un builder y se valida al hacer `build()`:

```java
EngineConfig config = EngineConfig.builder()
        .fixedStep(1.0 / 60.0)
        .maxCatchUpSteps(8)
        .timeScale(1.0)
        .startPaused(false)
        .metrics(true)
        .frameLimit(-1)
        .targetHz(0)
        .window(1280, 720)
        .vsync(true)
        .headless(false)
        .disable("audio")
        .priority("render", 1000)
        .build();
```

| Método | Por defecto | Significado |
|---|---|---|
| `fixedStep(double)` | `1/60` | Tamaño del paso de simulación, en segundos |
| `maxCatchUpSteps(int)` | `8` | Máximo de pasos por frame |
| `timeScale(double)` | `1.0` | Escala inicial de simulación; `0` congela |
| `startPaused(boolean)` | `false` | Arrancar en pausa |
| `metrics(boolean)` | `true` | Medir tiempos por módulo |
| `frameLimit(long)` | `-1` | Frames antes de terminar; `-1` sin límite |
| `targetHz(double)` | `0` | Ritmo propio en Hz; `0` sin límite |
| `window(int,int)` | `1280x720` | Tamaño inicial de la ventana de la demo |
| `vsync(boolean)` | `true` | Sincronización vertical |
| `headless(boolean)` | `false` | La demo no instala ventana ni render |
| `enable(String)` / `disable(String)` | — | Activa/desactiva por id |
| `priority(String,int)` | — | Cambia la prioridad por id |

La configuración es inmutable. `toBuilder()` permite derivar una nueva.

## 2. Precedencia

```text
valores por defecto
  → builder de la aplicación
    → flags de línea de comandos
      → prioridad/estado por id en el momento de instalar
```

Los flags se aplican sobre la configuración base que recibe `CommandLine.parse`:

```java
EngineConfig base = EngineConfig.builder().window(1280, 720).build();
CommandLine.Options options = CommandLine.parse(args, base);
Engine engine = new Engine(options.config());
```

`options.help()` y `options.list()` son indicaciones para el arranque; no son
parte de `EngineConfig`.

## 3. Flags

| Flag | Valor | Efecto |
|---|---|---|
| `--help`, `-h` | — | Muestra la ayuda |
| `--list` | — | Lista los módulos instalados y sale |
| `--frames N` | entero ≥ 0, `-1` sin límite | Frames antes de terminar |
| `--hz R`, `--target-hz R` | número ≥ 0 | Ritmo objetivo; `0` sin límite |
| `--fixed-dt S` | número > 0 | Paso de simulación en segundos |
| `--max-steps N` | entero ≥ 1 | Tope de pasos por frame |
| `--time-scale X` | número ≥ 0 | Escala inicial |
| `--pause` | — | Arranca en pausa |
| `--headless` | — | La demo no instala ventana ni render |
| `--window ANCHOxALTO` | dos enteros > 0 | Tamaño inicial |
| `--vsync` / `--no-vsync` | — | Sincronización vertical |
| `--metrics` / `--no-metrics` | — | Medición de tiempos |
| `--disable ID` | id | Desactiva un módulo |
| `--enable ID` | id | Activa un módulo |
| `--priority ID=N` | `id=entero` | Cambia la prioridad |

Se admiten las formas `--flag valor` y `--flag=valor`. Los switches no admiten
valor (`--help=si` es un error).

## 4. Ids y validación

El id es el de `@EngineModule(id = ...)`. La configuración se aplica cuando la
pieza se instala:

```bash
./gradlew :demo:run --args='--disable render --priority orbit=5'
```

- Un `--disable` deja la pieza fuera de la lista y del ciclo de vida.
- Un `--priority` puede reordenarla; si el nuevo tier mezcla cadencias, el
  motor falla con un error que nombra las piezas.
- Un id desconocido **no se ignora**: al arrancar, `validateConfiguration()`
  enumera los ids que existen y falla. Es la diferencia entre un flag olvidado y
  un flag que no hacía nada.

Los ids desactivados cuentan como conocidos: `--disable audio` es válido si
`audio` existe, aunque no llegue a instalarse.

## 5. `--headless`

Es una opción de la demo, no del núcleo. `DemoMain` la lee y decide no instalar
`InterpolationSystem`, `WindowModule`, `InputModule`, `OrbitCameraController`,
`FirstPersonCameraController`, `DemoCameraMode`, `DemoControls` ni `Renderer3D`.
El resto del motor funciona igual:

```bash
./gradlew :demo:run --args='--headless --frames 120 --hz 60'
```

El flag queda en `EngineConfig` porque la demo lo necesita antes de construir la
lista de módulos. Un proyecto propio puede ignorarlo o darle otro uso.

## 6. `--frames` y `--hz`

- `--frames N` cuenta **frames**, no pasos. Un frame en pausa cuenta, y un frame
  con tres pasos cuenta uno.
- `--hz 60` marca el ritmo del bucle con `LockSupport.parkNanos`. Sin `--hz`, el
  renderer con vsync marca el ritmo; en headless el bucle corre lo más rápido
  que puede.
- `--hz 0` no fija ritmo. Es distinto de `--hz` sin valor, que es un error.

## 7. `--list`

```text
Módulos instalados:
  window         prioridad=   0  libre  activo
  orbit          prioridad=  10  fijo   activo
  spin           prioridad=  20  fijo   activo
  camera         prioridad= 900  libre  activo
  controls       prioridad= 950  libre  activo
  render         prioridad=1000  libre  activo
  metrics-log    prioridad=1100  libre  activo
Total: 7
```

`--list` no arranca el motor: no crea ventana ni contexto OpenGL. Es seguro en
headless y sirve para comprobar la configuración antes de ejecutar.

## 8. Configurar por código

La configuración tipada es la fuente de verdad; los flags son una capa cómoda:

```java
EngineConfig config = EngineConfig.builder()
        .fixedStep(1.0 / 120.0)
        .maxCatchUpSteps(4)
        .disable("metrics-log")
        .build();
```

Para cambiar la prioridad de una pieza en código sin tocar su anotación:

```java
EngineConfig config = EngineConfig.builder()
        .priority("spin", 5)
        .build();
```

La anotación sigue siendo el valor por defecto; la configuración solo lo
sobrescribe para esa ejecución.
