# Mandarina

Motor 3D mínimo en Java 21 cuyo protagonista es **el bucle**. Una sola lista de
módulos ordenada por prioridad, simulación a paso fijo, render libre, pausa,
escala de tiempo, paso manual, métricas y altas/bajas en caliente. El render 3D
existe para demostrar que el bucle funciona, no al revés.

> **In English:** Mandarina is a minimal 3D engine in Java 21 built around a single priority-ordered module loop: fixed-step simulation, free-running render, pause, time scale, manual stepping, metrics and hot add/remove of modules. Rendering (LWJGL / OpenGL 3.3) exists to prove the loop works. Includes an ECS, annotation processor, interactive debug UI and Gradle test suite.


## Requisitos

- JDK 17 o superior para ejecutar Gradle.
- El build usa un **toolchain Java 21**: si el JDK 21 no está instalado, Gradle
  lo descarga automáticamente la primera vez (necesita red). Si ya tienes JDK 21,
  no descarga nada.
- Linux o Windows.
- No hace falta instalar Gradle: el wrapper está incluido.

El build fija `--release 21`; el toolchain evita depender del `JAVA_HOME` del
sistema.

## Arranque rápido

```bash
./gradlew :demo:run                  # ventana con cubos orbitando
./gradlew :demo:run --args='--frames 300'
./gradlew :demo:run --args='--headless --frames 120 --hz 60'
./gradlew test                       # toda la suite
./gradlew build                      # JARs y distribución
./gradlew publishToMavenLocal        # artefactos mandarina:*:0.1.1
```

En Windows:

```bat
gradlew.bat :demo:run
```

Controles de la demo: `Espacio` pausa, `.` avanza un paso, `+`/`-` cambia la
escala de tiempo, `0` la reinicia, `R` añade o quita un sistema en caliente,
`C` alterna cámara orbital / primera persona, `Esc` o `Q` cierran. En primera
persona, el ratón mira y `WASD` o las flechas desplazan la cámara. Al pausar se
abre un menú con `CONTINUAR`, `PASO` y `SALIR`, navegable con el ratón o con
`Tab` y `Enter`.

## Estructura

```
engine/      núcleo sin LWJGL: bucle, ECS, matemática, servicios, configuración
processor/   anotación @EngineModule y generador del registro en compilación
render/      módulo LWJGL/OpenGL 3.3: ventana, entrada, cámara, mallas, sprites, UI, layout, overlay
collision/   AABB/OBB, raycast, movimiento con deslizamiento y escalones
demo/        escena de cubos, sistemas y controles
docs/        manual de referencia en español
```

El núcleo no depende de OpenGL. `render` es una pieza instalable más; se puede
omitir y el bucle sigue funcionando (modo `--headless`).

La demo carga un cubo texturizado desde OBJ/PNG y lo mezcla con los cubos de
colores. La carga de assets está en
[`docs/14-carga-de-mallas-y-texturas.md`](docs/14-carga-de-mallas-y-texturas.md).

## Las ideas que sostienen el proyecto

- **Un solo bucle.** Módulos y sistemas se agendan juntos; la prioridad decide
  el orden y la cadencia se declara implementando una interfaz.
- **Sin magia de classpath.** El procesador de anotaciones genera el registro en
  compilación; no hay escaneo de directorios ni jars.
- **Servicios tipados.** `EngineServices.require(...)` falla con un mensaje útil;
  no hay bolsa global de objetos.
- **ECS pragmático.** Entidades con generación, un almacén por tipo de
  componente y consultas que devuelven instantáneas.
- **Concurrencia explícita por prioridad.** Misma prioridad = paralelo; un tier
  de una sola pieza corre en el hilo del bucle, que es lo que mantiene OpenGL
  donde tiene que estar.
- **Cambios en caliente sin recargar clases.** `add`, `remove` y `disable` se
  aplican en la frontera de un frame.
- **Assets separados de OpenGL.** OBJ y PNG se cargan en CPU (`Assets`,
  `ObjLoader`, `ImageLoader`) y el renderer los sube una sola vez por modelo.
- **Colisión geométrica genérica.** Cajas locales transformadas por una matriz
  (`MatrixTransform`), OBB, raycast, triggers y `moveAndSlide`; sin física de
  juego ni reglas de un género concreto.
- **Entrada por acciones.** El juego pregunta por `"forward"` o `"jump"`, no por
  códigos de GLFW; la ventana traduce teclas y el ratón una sola vez.
- **Cámara desacoplada.** `Camera` solo construye vista y proyección; los
  controladores orbital y en primera persona son piezas sustituibles.
- **Interpolación opt-in.** `InterpolationSystem` guarda el estado anterior y el
  renderer dibuja con `alpha`; si no se instala, todo sigue funcionando.
- **Sprites genéricos.** Quads texturizados con billboard, capas, transparencia
  y animación por fotogramas; sin enemigos ni reglas de juego.
- **UI inmediata con layout.** HUD y menús con texto, rectángulos, imágenes,
  botones, sliders, foco y ratón. El layout se recalcula en un módulo del bucle;
  el árbol guarda geometría, no widgets retenidos.
- **Consumible desde otro repo.** `maven-publish` y composite build para que el
  juego viva fuera del motor.

## Documentación

El manual completo está en [`docs/`](docs/README.md). Empieza por
[`docs/01-primer-proyecto.md`](docs/01-primer-proyecto.md) si vas a usar el
motor, o por [`docs/03-el-bucle.md`](docs/03-el-bucle.md) si quieres entender lo
que hace distinto a Mandarina.

## Estado

Primera versión funcional: bucle, ECS, procesador, matemática, render 3D mínimo,
carga de mallas OBJ y texturas PNG/JPEG, entrada por acciones, cámaras orbital y
en primera persona, interpolación opt-in, sprites con billboard y animación,
UI inmediata e interactiva para HUD y menús, con layout automático, foco y ratón,
colisión AABB/OBB con raycast y movimiento, publicación Maven, demo y tests. La
recarga de clases en caliente no está implementada; el alta y baja de piezas sí.
El render no carga materiales `.mtl` ni glTF: dibuja mallas OBJ texturizadas con
un shader con iluminación direccional.
