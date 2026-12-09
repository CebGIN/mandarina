# Entrada y cámara

La entrada no está atada a una tecla concreta ni a un juego concreto. El código
de juego pregunta por **acciones**; el mapa de acciones decide qué teclas y
botones las activan. La cámara es una pieza genérica y los controles orbitales
son una implementación intercambiable.

## 1. Capas

```text
GLFW (Window)
   │  teclas, botones, deltas, rueda
   ▼
InputSource  ← contrato sin LWJGL
   │
   ▼
Input + InputMap  ← acciones: "forward", "jump", "shoot"
   │
   ├── lógica del juego
   ├── DemoControls
   └── OrbitCameraController → Camera → Renderer3D
```

`Window` implementa `InputSource`. `Input` combina esa fuente con un `InputMap`.
El paquete `mandarina.input` no importa GLFW; se puede probar con una fuente
falsa.

## 2. Teclas y botones

`Key` y `MouseButton` son enums estables. No hace falta importar
`org.lwjgl.glfw.GLFW` en el juego.

```java
import mandarina.input.Key;
import mandarina.input.MouseButton;

input.isKeyDown(Key.LEFT_SHIFT);
input.wasMousePressed(MouseButton.RIGHT);
```

`Key` cubre letras, dígitos, flechas, modificadores, teclado numérico y teclas
de función. Para una tecla no listada, baja a `Window`:

```java
window.isKeyDown(GLFW.GLFW_KEY_F13);
```

## 3. `InputMap`

El mapa asocia nombres de acción con una o varias entradas:

```java
InputMap map = InputMap.builder()
        .bind("forward", Key.W, Key.UP)
        .bind("back", Key.S, Key.DOWN)
        .bind("left", Key.A, Key.LEFT)
        .bind("right", Key.D, Key.RIGHT)
        .bind("jump", Key.SPACE)
        .bind("pause", Key.ESCAPE)
        .bindMouse("shoot", MouseButton.LEFT)
        .build();
```

Reglas:

- Una acción puede tener varias teclas y varios botones.
- Varias acciones pueden compartir una tecla.
- Las llamadas sucesivas para la misma acción acumulan sin duplicar.
- El mapa es inmutable una vez construido.

`InputMap.empty()` crea un mapa sin acciones. Consultar una acción inexistente
lanza una excepción con la lista de acciones disponibles: es mejor un error claro
que un `false` silencioso por una errata.

## 4. `Input`

`Input` es el servicio que consume el juego:

```java
boolean adelante = input.isDown("forward");
boolean saltoNuevo = input.wasPressed("jump");
float giro = input.axis("left", "right"); // -1, 0 o 1
```

- `isDown(action)`: alguna entrada de la acción está mantenida.
- `wasPressed(action)`: alguna se pulsó en este frame.
- `axis(negativa, positiva)`: resta las dos acciones; si ambas están activas
  devuelve 0.
- `mouseDeltaX()` / `mouseDeltaY()`: movimiento acumulado del frame.
- `scrollDelta()`: rueda acumulada.

También hay consultas directas (`isKeyDown`, `wasKeyPressed`, etc.) para casos
puntuales. Las pulsaciones de un solo frame se limpian en `Window.endFrame()`,
que el renderer llama al final.

## 5. Instalación

```java
InputMap map = InputMap.builder()
        .bind("forward", Key.W)
        .bind("jump", Key.SPACE)
        .build();

engine.install(new WindowModule(1280, 720, true));
engine.install(new InputModule(map));
engine.install(new OrbitCameraController());
```

Prioridades:

| Módulo | Prioridad | Por qué |
|---|---|---|
| `WindowModule` | 0 | Crea la ventana y hace `pollEvents` |
| `InputModule` | 800 | Publica `Input` antes de cámara y controles |
| `OrbitCameraController` | 900 | Actualiza la cámara antes del render |
| `FirstPersonCameraController` | 901 | Mira en primera persona y, opcionalmente, se desplaza |
| `DemoControls` | 950 | Lee acciones antes del render |
| `Renderer3D` | 1000 | Dibuja y limpia la entrada del frame |

`InputModule` no hace trabajo por frame: su `onStart` registra el servicio y su
`onFrame` está vacío. Existe para que el orden de arranque sea explícito.

## 6. Captura del cursor

Para una vista en primera persona:

```java
input.setCursorCaptured(true);   // oculta y bloquea el cursor
input.setCursorCaptured(false);  // libera el cursor para un menú
```

Con el cursor capturado, GLFW entrega movimiento relativo sin límites. Al
cambiar de modo se descarta el primer delta para que la cámara no dé un salto.

Patrón típico:

```java
if (input.wasPressed("pause")) {
    boolean capturar = !input.isCursorCaptured();
    input.setCursorCaptured(capturar);
    control.togglePause();
}
```

## 7. `Camera` genérica

`Camera` solo guarda posición, objetivo, vector "arriba", FOV y planos de
recorte:

```java
Camera camera = new Camera();
camera.lookAt(new Vec3(0, 2, 8), new Vec3(0, 2, 0));
camera.setFovY((float) Math.toRadians(70));
camera.setNear(0.05f);
camera.setFar(500f);
```

Métodos útiles:

```java
Mat4 view = camera.view();
Mat4 projection = camera.projection((float) width / height);
Vec3 forward = camera.forward();
Vec3 right = camera.right();
```

`forward()` y `right()` permiten mover al jugador respecto de la vista sin
depender de una cámara orbital:

```java
Vec3 adelante = camera.forward().withY(0).normalize();
Vec3 derecha = camera.right().withY(0).normalize();

Vec3 direccion = adelante.scale(input.axis("back", "forward"))
        .add(derecha.scale(input.axis("left", "right")));
```

La colisión puede consumir esa dirección en `CollisionWorld.move(...)`; ver
[Colisión](15-colision.md).

## 8. Controladores de cámara

### Orbital

`OrbitCameraController` es el controlador de la demo: mantiene objetivo,
distancia, yaw y pitch, y escribe el resultado en la cámara.

```java
OrbitCameraController orbit = new OrbitCameraController()
        .setTarget(Vec3.ZERO)
        .setDistance(16)
        .setAngles(0.65f, 0.42f)
        .setDistanceLimits(2.5f, 80f);
```

- Arrastrar con el botón configurado (izquierdo por defecto) gira.
- La rueda acerca o aleja.
- El pitch está limitado a ±83° para no cruzar el polo.
- `orbit(...)` y `zoom(...)` son públicos por si otro control los llama.

### Primera persona

`FirstPersonCameraController` mantiene posición, yaw y pitch. Mira con el ratón
y, si se configura velocidad, se desplaza con acciones:

```java
FirstPersonCameraController fps = new FirstPersonCameraController()
        .setMoveSpeed(4)
        .setEnabled(false);
engine.install(fps);
```

- `syncFromCamera()` copia la pose actual para entrar sin saltos.
- Con `moveSpeed = 0` solo mira; el juego mueve al jugador con colisión.
- Con velocidad, necesita `forward`, `back`, `left` y `right`.
- Las flechas y `WASD` se pueden mapear a las mismas acciones.
- El pitch está limitado a ±89°.

Los dos controladores pueden convivir instalados. Solo uno debe estar
habilitado; `setEnabled(false)` desactiva sus escrituras sin quitarlo del motor.
La demo instala ambos y alterna con `C`.

Como son módulos, se pueden quitar y sustituir en caliente sin tocar el
renderer.

## 9. Interpolación de render

`InterpolationSystem` guarda el estado anterior de cada `Transform` antes de que
los sistemas de juego lo modifiquen. `Renderer3D` interpola con `alpha` para que
el movimiento a paso fijo se vea suave.

```java
engine.install(new InterpolationSystem());
```

- Es opt-in y va en prioridad `-1000`, antes de los sistemas de juego.
- Solo interpola `Transform`; `MatrixTransform` no se interpola.
- Sin el sistema, el renderer dibuja el estado actual.
- La rotación se interpola en Euler; giros que cruzan `±PI` pueden tomar el
  camino largo.

## 10. Límites actuales

- No hay gamepads ni acciones analógicas.
- No hay repetición de tecla configurable.
- No hay edición de bindings en runtime; el mapa se construye al arrancar.
- `wasPressed(...)` es una pulsación **por frame**. Si un sistema de paso fijo
  puede ejecutarse varias veces en el mismo frame, protege la acción con estado
  del juego (por ejemplo, «solo salto si estoy en el suelo») en vez de confiar en
  que la pulsación se consume una sola vez.
- El movimiento de `FirstPersonCameraController` es libre y no resuelve
  colisión; para un jugador usa `CollisionWorld` desde la lógica del juego.
- La captura del cursor es de la ventana; si el consumidor abre menús propios,
  debe alternarla explícitamente.
- `Key` no incluye todas las teclas de GLFW; `Window.isKeyDown(int)` sigue
  disponible como escape.
