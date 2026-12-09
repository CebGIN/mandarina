# Primer proyecto

## 1. Requisitos

- JDK 17 o superior para arrancar Gradle.
- El build usa un toolchain Java 21; si falta, Gradle lo descarga la primera vez
  (necesita red). Si ya tienes JDK 21, se usa directamente.
- Linux o Windows.
- Nada más: Gradle viene en el wrapper y las dependencias se descargan de Maven
  Central la primera vez.

Comprueba que el proyecto compila:

```bash
./gradlew build
```

## 2. Ejecutar la demo

```bash
./gradlew :demo:run
```

La demo abre una ventana de 1280x720 con cubos orbitando. Los controles están en
la portada del repositorio y en el capítulo [El bucle](03-el-bucle.md).

Sin pantalla (servidor, CI, SSH sin X11):

```bash
./gradlew :demo:run --args='--headless --frames 120 --hz 60'
```

`--headless` no instala ventana ni render; el bucle, el ECS y las métricas se
ejecutan igual.

## 3. Crear un módulo

Un módulo es una clase anotada que implementa una cadencia. El ejemplo mínimo,
de paso fijo:

```java
package mi.juego;

import mandarina.core.EngineModule;
import mandarina.core.FixedStep;
import mandarina.core.StepContext;

@EngineModule(id = "reloj", priority = 10)
public final class Reloj implements FixedStep {

    @Override
    public void onFixedStep(StepContext step) {
        // se llama con un delta fijo, una o más veces por frame
    }
}
```

Y uno libre, que corre una vez por frame:

```java
package mi.juego;

import mandarina.core.EngineModule;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;

@EngineModule(id = "hud", priority = 500)
public final class Hud implements FreeStep {

    @Override
    public void onFrame(FrameContext frame) {
        // render, entrada, animaciones visuales, métricas
    }
}
```

La anotación solo declara identidad, orden y si se puede instalar sola. La
cadencia se declara implementando `FixedStep` o `FreeStep`; no hay una anotación
con cinco parámetros numéricos.

## 4. Registro automático

Si la clase tiene constructor público sin argumentos, el procesador de
anotaciones genera un registro en compilación:

```java
import demo.registry.MandarinaRegistry;

MandarinaRegistry.install(engine);
```

Ese código es equivalente a `engine.install(new Reloj())`, pero escrito por el
procesador. No hay escaneo de classpath: el registro se genera al compilar y se
llama explícitamente desde el arranque.

En un módulo de Gradle nuevo hay que configurar el paquete del registro:

```groovy
dependencies {
    annotationProcessor project(':processor')
}

tasks.withType(JavaCompile).configureEach {
    options.compilerArgs += ['-Amandarina.registryPackage=mi.juego.registry']
}
```

Cada módulo de Gradle debe usar un paquete distinto. Si una pieza necesita
dependencias en el constructor, se marca `autoInstall = false` y se instala a
mano:

```java
@EngineModule(id = "fisica", priority = 20, autoInstall = false)
public final class Fisica implements FixedStep {
    public Fisica(World world, EngineServices services) { ... }
}

engine.install(new Fisica(engine.world(), engine.services()));
```

## 5. Arrancar el motor

El esqueleto de una aplicación:

```java
import mandarina.core.Engine;
import mandarina.core.EngineConfig;

EngineConfig config = EngineConfig.builder()
        .fixedStep(1.0 / 60.0)
        .maxCatchUpSteps(8)
        .build();

Engine engine = new Engine(config);
engine.install(new Reloj());
long frames = engine.run();   // bloquea hasta que alguien pida el apagado
```

`engine.run()` usa el reloj real. Para tests o para conducir el motor desde otro
bucle, usa `engine.tick(dt)` con un delta explícito; es determinista.

## 6. Pedir servicios

Los módulos no se referencian entre sí. Piden interfaces en `onStart`:

```java
@Override
public void onStart(EngineServices services) {
    World world = services.require(World.class, "reloj");
    EngineControl control = services.require(EngineControl.class, "reloj");
}
```

El motor registra `EngineControl`, `World`, `Metrics` y `EngineConfig`. La
aplicación registra el resto antes de arrancar:

```java
engine.services().register(Camera.class, new Camera());
```

Si falta un servicio, el error dice qué se pidió y qué hay disponible. No hay un
`get` que devuelva `null`.

## 7. Configurar sin recompilar

`EngineConfig` es tipada y los flags la sobrescriben:

```bash
./gradlew :demo:run --args='--disable render --pause --time-scale 0.5'
```

La lista completa está en [Configuración y CLI](07-configuracion-y-cli.md). Los
ids son los de `@EngineModule(id = ...)`; un id desconocido es un error.

## 8. Siguientes pasos

- [El bucle](03-el-bucle.md) para entender el orden y la concurrencia.
- [Módulos y sistemas](04-modulos-y-sistemas.md) para el contrato completo.
- [ECS](05-ecs.md) para entidades y componentes.
- [Render](08-render.md) para ventana, cámara y dibujo.
- [Entrada y cámara](16-entrada-y-camara.md) para acciones, ratón y controles.
- [Publicación](17-publicacion.md) para consumir el motor desde otro repo.
- [Sprites y billboards](18-sprites.md) para quads, animación y orden de dibujo.
- [UI de pantalla](19-ui.md) para HUD, capas, anclas, texto e imágenes.
- [UI interactiva y layout automático](20-ui-interactiva.md) para widgets, foco y ratón.
