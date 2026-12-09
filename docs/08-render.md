# Render

El render es un módulo opcional. El núcleo no depende de LWJGL: puedes usar
`engine` en un servidor sin ventana y el bucle, el ECS y las métricas funcionan
igual.

## 1. Piezas del módulo

| Clase | Prioridad | Cadencia | Responsabilidad |
|---|---|---|---|
| `WindowModule` | 0 | libre | Crear la ventana, publicar `Window`, hacer `glfwPollEvents` |
| `SpriteAnimationSystem` | 30 | fijo | Avanzar animaciones de sprites (opt-in) |
| `InputModule` | 800 | libre | Publicar `Input` a partir de la ventana y el `InputMap` |
| `OrbitCameraController` | 900 | libre | Orbitar y hacer zoom con el ratón |
| `FirstPersonCameraController` | 901 | libre | Mirar en primera persona y, opcionalmente, desplazarse |
| `DemoControls` | 950 | libre | Teclado de la demo (vive en `demo`, no en `render`) |
| `UiLayoutModule` | 965 | libre | Recalcular el árbol de layout (opt-in) |
| `UiModule` | 970 | libre | Publicar `Ui` y capturar la entrada del frame (opt-in) |
| `Renderer3D` | 1000 | libre | Dibujar mallas, sprites, UI, overlay y swap de buffers |

Todas están solas en su tier, así que el motor las ejecuta en el hilo del bucle.
El renderer es el último: la simulación, la entrada y la cámara ya terminaron.
`SpriteAnimationSystem` es un sistema de paso fijo que se instala aparte.

Los dos controladores de cámara pueden estar instalados a la vez, pero solo uno
debe estar habilitado. `setEnabled(false)` los deja montados sin que escriban en
la `Camera`.

## 2. Instalación

```java
Engine engine = new Engine(config);
engine.services().register(Camera.class, new Camera());

InputMap input = InputMap.builder()
        .bind("pause", Key.SPACE)
        .bind("quit", Key.ESCAPE, Key.Q)
        .build();

engine.install(new WindowModule(config.windowWidth(), config.windowHeight(), config.vsync()));
engine.install(new InputModule(input));
engine.install(new OrbitCameraController().setDistance(16));
engine.install(new Renderer3D());
```

El orden de instalación no importa; el de **arranque** sí. `WindowModule` tiene
prioridad 0 y registra el servicio `Window` en su `onStart`; `InputModule` (800)
lo pide después y publica `Input`; el controlador de cámara (900) y el renderer
(1000) los encuentran ya disponibles.

`WindowModule` no dibuja: crea la ventana y hace `pollEvents`. `InputModule` no
hace trabajo por frame: solo traduce la ventana a acciones. `Renderer3D` no crea
la ventana: dibuja, intercambia buffers y limpia la entrada de un frame. Esa
separación permite probar el bucle sin GL.

## 3. OpenGL

- Contexto **OpenGL 3.3 core** vía GLFW.
- Shader de vértices/fragmentos con iluminación direccional simple y textura difusa.
- Mallas OBJ con posiciones, normales y UV; texturas PNG/JPEG. El detalle está
  en [Carga de mallas y texturas](14-carga-de-mallas-y-texturas.md).
- Un cubo unitario integrado (`Model.CUBE`) para ejemplos y colores planos.
- `glEnable(GL_DEPTH_TEST)`, sin culling (las caras están definidas para
  dibujarse desde ambos lados si hace falta).
- Overlay de texto con una fuente bitmap 5x7 incluida en el código.
- Título de ventana actualizado con FPS, tiempo de frame y entidades.

El renderer consulta el mundo:

```java
for (Entity entity : world.query(MeshRenderer.class)) {
    Mat4 model = WorldMatrices.interpolatedMatrix(world, entity, (float) frame.alpha());
    MeshRenderer renderer = world.require(entity, MeshRenderer.class);
    // mesh = renderer.model().mesh(); texture = renderer.model().texture();
    // tint = renderer.tint();
}
```

`MatrixTransform` es la fuente canónica; `Transform` sigue funcionando como
atajo. Si una entidad tiene ambos, gana `MatrixTransform`.

Para añadir un cubo de color:

```java
Entity entity = world.create();
world.add(entity, new Transform(new Vec3(0, 0, 0)));
world.add(entity, new MeshRenderer(new Vec3(0.9f, 0.4f, 0.3f)));
```

Para añadir un modelo texturizado:

```java
Assets assets = new Assets();
Model crate = assets.model("assets/models/crate.obj", "assets/textures/checker.png");

Entity entity = world.create();
world.add(entity, new Transform(new Vec3(0, 0, 0)));
world.add(entity, new MeshRenderer(crate, Vec3.ONE));
```

## 4. Cámara

`Camera` es genérica: posición, objetivo, vector "arriba", campo de visión y
planos de recorte. No guarda estado de órbita.

```java
Camera camera = new Camera();
camera.lookAt(new Vec3(0, 3, 10), Vec3.ZERO);
camera.setFovY((float) Math.toRadians(70));
camera.setNear(0.1f);
camera.setFar(500);
```

- `view()` construye `lookAt(posición, objetivo, arriba)`.
- `projection(aspect)` construye la perspectiva con el aspecto actual.
- `forward()` y `right()` devuelven la base de la cámara para movimiento.
- `lookAt(...)` cambia posición y objetivo; `setTarget(...)` solo el objetivo.

`OrbitCameraController` es una pieza intercambiable que mantiene el estado de
órbita y escribe en la cámara:

```java
OrbitCameraController orbit = new OrbitCameraController()
        .setTarget(Vec3.ZERO)
        .setDistance(16)
        .setAngles(0.65f, 0.42f);
```

- `orbit(deltaYaw, deltaPitch)` gira; el pitch está limitado a ±83°.
- `zoom(amount)` acerca o aleja; el controlador pasa la rueda.
- `setDistanceLimits(min, max)` acota el zoom.

El controlador lee el ratón solo cuando el botón configurado está pulsado; así
se puede mover el cursor sin girar la cámara. Por defecto es el izquierdo.

`FirstPersonCameraController` completa la pareja: mira con el ratón y, si se le
da velocidad, se desplaza como cámara de espectador.

```java
FirstPersonCameraController fps = new FirstPersonCameraController()
        .setMoveSpeed(4)
        .setEnabled(false);
engine.install(fps);

// Al entrar en primera persona:
fps.syncFromCamera();
fps.setEnabled(true);
input.setCursorCaptured(true);
```

- `syncFromCamera()` copia posición y orientación para no dar un salto al
  cambiar de controlador.
- Con `moveSpeed = 0` solo mira; el consumidor mueve al jugador con
  `CollisionWorld`.
- El desplazamiento necesita las acciones `forward`, `back`, `left` y `right`.
- `setEnabled(false)` deja el módulo instalado pero sin tocar la cámara.

## 4.1 Interpolación de render

El motor simula a paso fijo y dibuja a la frecuencia del frame. Para evitar
saltos visuales, `InterpolationSystem` guarda `PreviousTransform` al principio
de cada paso fijo y `Renderer3D` dibuja entre ese estado y el actual usando
`FrameContext.alpha`.

```java
engine.install(new InterpolationSystem()); // prioridad -1000, opt-in
```

Es opt-in: si no se instala, el renderer usa la transformación actual. Solo
interpola entidades con `Transform`; `MatrixTransform` mantiene su precedencia y
se dibuja sin interpolar. Los sistemas de juego deben tener prioridad mayor que
`InterpolationSystem`.

## 4.2 Sprites

`Renderer3D` dibuja los quads de las entidades que tengan `Sprite` después de las
mallas opacas y antes del overlay. El pase usa su propio shader sin iluminación,
mezcla alfa y orden por capa/distancia. `BillboardMode` decide si el sprite mira
a la cámara, gira solo sobre Y o usa la rotación de la entidad.

Para animar fotogramas se instala `SpriteAnimationSystem`:

```java
engine.install(new SpriteAnimationSystem());
```

El detalle está en [Sprites y billboards](18-sprites.md).

## 4.3 UI de pantalla

`UiModule` publica un servicio `Ui` inmediato para HUD y menús. El renderer lo
dibuja después de los sprites y antes del overlay de métricas:

```java
engine.install(new UiModule());
```

Un módulo consumidor añade órdenes con anclas relativas a la ventana:

```java
ui.layer(UiLayer.HUD);
ui.rect(Anchor.BOTTOM_LEFT, 16, -16, 360, 112, panel);
ui.text("VIDA 100", Anchor.TOP_LEFT, 16, 16, 2, white);
ui.image(icon, Anchor.TOP_RIGHT, -16, 16, 96, 96);
```

La UI se limpia automáticamente al principio de cada frame. El detalle está en
[UI de pantalla](19-ui.md).

Para menús con widgets y layout automático se instala además
`UiLayoutModule`:

```java
engine.services().register(UiLayout.class, new UiLayout());
engine.install(new UiLayoutModule()); // prioridad 965
engine.install(new UiModule());       // prioridad 970
```

El árbol de `UiLayout` se calcula antes de que la UI dibuje. Los widgets usan
`UiId`, foco, ratón y estilos. El detalle está en
[UI interactiva y layout automático](20-ui-interactiva.md).

## 5. Entrada

La demo y los controles de cámara consultan **acciones**, no códigos de GLFW.
El detalle está en [Entrada y cámara](16-entrada-y-camara.md).

```java
InputMap map = InputMap.builder()
        .bind("forward", Key.W, Key.UP)
        .bind("back", Key.S, Key.DOWN)
        .bind("jump", Key.SPACE)
        .bindMouse("shoot", MouseButton.LEFT)
        .build();

Input input = ...; // servicio publicado por InputModule
float adelante = input.axis("back", "forward"); // -1, 0 o 1
if (input.wasPressed("jump")) { /* saltar */ }
```

`Window` sigue exponiendo lo mínimo por si hace falta bajar de nivel:

| Método | Significado |
|---|---|
| `isKeyDown(key)` | Tecla mantenida |
| `wasKeyPressed(key)` | Pulsada en este frame; se limpia en `endFrame()` |
| `isMouseDown(button)` | Botón mantenido |
| `wasMousePressed(button)` | Pulsado en este frame |
| `mouseDeltaX()` / `mouseDeltaY()` | Movimiento acumulado del frame |
| `scrollDelta()` | Rueda acumulada del frame |
| `setCursorCaptured(boolean)` | Captura o libera el cursor |
| `cursorX()` / `cursorY()` | Posición del cursor en la ventana |
| `pollEvents()` | Procesa eventos GLFW |
| `endFrame()` | Swap de buffers y limpieza de entrada |

`Window` implementa `InputSource`; las constantes de teclas de GLFW ya no son
necesarias en el juego. El renderer llama a `endFrame()` al final; si otro
módulo lee entrada después del renderer, ya verá los contadores a cero.

## 6. Recursos y cierre

`Renderer3D.onStop()` libera el overlay, la UI, las mallas, las texturas y el
shader. `WindowModule.onStop()` cierra la ventana y termina GLFW. El orden de
parada es inverso a la prioridad: primero el render (1000), después la UI (970) y
la ventana (0), así que el contexto sigue vivo mientras se liberan los recursos
de GPU.

Si la ventana se cierra con la X, `WindowModule` pide el apagado al motor; el
frame actual termina y se ejecuta el cierre ordenado.

## 7. Linux y Windows

El módulo declara nativos de LWJGL para ambos sistemas:

```groovy
runtimeOnly "org.lwjgl:lwjgl:3.3.6:natives-linux"
runtimeOnly "org.lwjgl:lwjgl:3.3.6:natives-windows"
// y lo mismo para glfw y opengl
```

El mismo `distZip` arranca en los dos; no hay código específico de sistema ni
rutas absolutas. En Linux hace falta un servidor gráfico (X11 o Wayland); en
Windows, drivers OpenGL 3.3 o superiores. Sin pantalla, usa `--headless`.

La demo también funciona en macOS si se añaden los nativos `natives-macos` y
`natives-macos-arm64`; no es un objetivo de esta versión.

## 8. Limitaciones

- Solo mallas OBJ; no glTF, FBX ni materiales `.mtl`.
- Texturas PNG/JPEG/GIF/BMP con una sola difusa; sin PBR.
- Sin animación esquelética.
- Una luz direccional; no hay sombras.
- Sin post-proceso ni framebuffer intermedio.
- Sin texto de juego con tipografía variable; la UI usa una fuente bitmap 5x7.
- Sin instancing: un draw call por entidad.
- Una ventana por proceso.

El propósito es demostrar el bucle y el ECS con una escena 3D real, no competir
con un motor gráfico. La estructura (`ShaderProgram`, `Mesh`, `Texture`,
`Camera`, `TextOverlay`, `Ui`) está pensada para crecer sin tocar el núcleo.
