# Render

El render es un módulo opcional. El núcleo no depende de LWJGL: puedes usar
`engine` en un servidor sin ventana y el bucle, el ECS y las métricas funcionan
igual.

## 1. Piezas del módulo

| Clase | Prioridad | Cadencia | Responsabilidad |
|---|---|---|---|
| `WindowModule` | 0 | libre | Crear la ventana, publicar `Window`, hacer `glfwPollEvents` |
| `CameraController` | 900 | libre | Orbitar y hacer zoom con el ratón |
| `DemoControls` | 950 | libre | Teclado de la demo |
| `Renderer3D` | 1000 | libre | Dibujar modelos, overlay y swap de buffers |

Todas están solas en su tier, así que el motor las ejecuta en el hilo del bucle.
El renderer es el último: la simulación y la cámara ya terminaron.

## 2. Instalación

```java
Engine engine = new Engine(config);

Camera camera = new Camera();
engine.services().register(Camera.class, camera);

engine.install(new WindowModule(config.windowWidth(), config.windowHeight(), config.vsync()));
engine.install(new CameraController());
engine.install(new Renderer3D());
engine.install(new DemoControls());
```

El orden de instalación no importa; el de **arranque** sí. `WindowModule` tiene
prioridad 0 y registra el servicio `Window` en su `onStart`; el renderer (1000)
lo pide después y lo encuentra.

`WindowModule` no dibuja: crea la ventana y hace `pollEvents`. `Renderer3D` no
crea la ventana: dibuja, intercambia buffers y limpia la entrada de un frame.
Esa separación permite probar el bucle sin GL.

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
    Mat4 model = WorldMatrices.matrixOf(world, entity); // MatrixTransform o Transform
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

`Camera` es una órbita alrededor de un objetivo:

```java
Camera camera = new Camera();
camera.setTarget(Vec3.ZERO);
camera.setDistance(16);
```

- `view()` construye `lookAt(posición, objetivo, arriba)`.
- `projection(aspect)` construye la perspectiva con el aspecto actual.
- `orbit(deltaYaw, deltaPitch)` gira; el pitch está limitado a ±83°.
- `zoom(amount)` acerca o aleja; el controlador pasa la rueda.

El controlador lee el ratón solo cuando el botón izquierdo está pulsado; así se
puede mover el cursor sin girar la cámara.

## 5. Entrada

`Window` expone lo mínimo:

| Método | Significado |
|---|---|
| `isKeyDown(key)` | Tecla mantenida |
| `wasKeyPressed(key)` | Pulsada en este frame; se limpia en `endFrame()` |
| `isMouseDown(button)` | Botón mantenido |
| `mouseDeltaX()` / `mouseDeltaY()` | Movimiento acumulado del frame |
| `scrollDelta()` | Rueda acumulada del frame |
| `pollEvents()` | Procesa eventos GLFW |
| `endFrame()` | Swap de buffers y limpieza de entrada |

Las constantes de teclas son las de GLFW (`GLFW.GLFW_KEY_SPACE`, etc.). El
renderer llama a `endFrame()` al final; si otro módulo lee entrada después del
renderer, ya verá los contadores a cero.

## 6. Recursos y cierre

`Renderer3D.onStop()` libera el overlay, la malla y el shader. `WindowModule.onStop()`
cierra la ventana y termina GLFW. El orden de parada es inverso a la prioridad:
primero el render (1000), después la ventana (0), así que el contexto sigue vivo
mientras se liberan los recursos de GPU.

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
- Sin texto de juego; el overlay es para depuración.
- Sin instancing: un draw call por entidad.
- Una ventana por proceso.

El propósito es demostrar el bucle y el ECS con una escena 3D real, no competir
con un motor gráfico. La estructura (`ShaderProgram`, `Mesh`, `Texture`,
`Camera`, `TextOverlay`) está pensada para crecer sin tocar el núcleo.
