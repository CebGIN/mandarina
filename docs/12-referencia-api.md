# Referencia de API

Firmas públicas de esta versión. Los paquetes se indican entre paréntesis.

## Núcleo (`mandarina.core`)

### `Engine`

```java
public final class Engine implements EngineControl

Engine(EngineConfig config)

Engine install(Module module)
void add(Module module)
boolean remove(String id)
boolean hasModule(String id)
void start()
void stop()
FrameReport tick(double frameDeltaSeconds)
long run()
long run(long maxFrames)

void requestShutdown()
boolean isPaused()
void pause()
void resume()
void togglePause()
void timeScale(double scale)
double timeScale()
void stepOnce()

EngineConfig config()
EngineServices services()
World world()
Metrics metrics()
long frameIndex()
List<ModuleInfo> listModules()
void validateConfiguration()
```

`install` solo antes de arrancar; `add` es la vía en caliente. `tick` arranca el
motor si hace falta. `run()` usa `frameLimit()` y `targetHz()` de la
configuración.

### `EngineConfig`

```java
public final class EngineConfig

static Builder builder()
static EngineConfig defaults()

double fixedStepSeconds()
int maxCatchUpSteps()
double initialTimeScale()
boolean startPaused()
boolean metricsEnabled()
long frameLimit()
double targetHz()
int windowWidth()
int windowHeight()
boolean vsync()
boolean headless()
Optional<ModuleSettings> settingsFor(String id)
Map<String, ModuleSettings> moduleSettings()
Builder toBuilder()

record ModuleSettings(boolean enabled, Integer priority)
```

Builder: `fixedStep`, `maxCatchUpSteps`, `timeScale`, `startPaused`, `metrics`,
`frameLimit`, `targetHz`, `window`, `vsync`, `headless`, `enable`, `disable`,
`priority`, `build`.

Valores por defecto: paso `1/60`, tope `8`, escala `1`, sin pausa, métricas
activas, sin límite de frames, sin Hz objetivo, ventana `1280x720`, vsync
activo, no headless.

### `CommandLine`

```java
static Options parse(String[] args, EngineConfig base)
static String help()

record Options(EngineConfig config, boolean help, boolean list)
```

### `EngineServices`

```java
public final class EngineServices

<T> void register(Class<T> type, T implementation)
<T> T require(Class<T> type)
<T> T require(Class<T> type, String requestedBy)
<T> Optional<T> find(Class<T> type)
Set<Class<?>> available()
boolean contains(Class<?> type)
```

### `EngineControl`

```java
void requestShutdown()
boolean isPaused()
void pause()
void resume()
default void togglePause()
void timeScale(double scale)
double timeScale()
void stepOnce()
void add(Module module)
boolean remove(String id)
boolean hasModule(String id)
```

### Módulos y contextos

```java
interface Module {
    default void onStart(EngineServices services)
    default void onStop()
}

interface FixedStep extends Module {
    void onFixedStep(StepContext step)
}

interface FreeStep extends Module {
    void onFrame(FrameContext frame)
}

record StepContext(long frame, int step, int steps,
                   double deltaSeconds, double alpha)

record FrameContext(long frame, double frameDeltaSeconds, double alpha,
                    double elapsedSeconds, boolean paused, double timeScale)

record FrameReport(long frame, int steps, int calls, double alpha, boolean paused)

enum Cadence { FIXED, FREE }

record ModuleInfo(String id, int priority, Cadence cadence, boolean enabled)
```

### `@EngineModule`

```java
@Retention(RUNTIME) @Target(TYPE)
@interface EngineModule {
    String id();
    int priority() default 0;
    boolean autoInstall() default true;
}
```

### `Metrics`

```java
Snapshot snapshot()
boolean timingEnabled()

record ModuleSample(String id, long calls, long failures,
                    double lastMillis, double averageMillis, double maxMillis)

record Snapshot(long frames, long totalSteps, double lastFrameMillis, double fps,
                double alpha, int lastSteps, boolean paused,
                List<ModuleSample> modules)
```

### Errores

```java
class EngineException extends RuntimeException
final class ConfigurationException extends EngineException
final class MissingServiceException extends EngineException {
    Class<?> requested()
}
```

### `EngineLog`

```java
static void redirect(PrintStream out, PrintStream err)
static void setQuiet(boolean quiet)
static void info(String tag, String message)
static void warn(String tag, String message)
static void error(String tag, String message)
static void error(String tag, String message, Throwable cause)
```

## ECS (`mandarina.ecs`)

### `Entity`

```java
record Entity(int id, int generation)
```

### `World`

```java
Entity create()
void destroy(Entity entity)
boolean isAlive(Entity entity)
int entityCount()

<T> void add(Entity entity, Class<T> type, T component)
<T> void add(Entity entity, T component)
<T> T get(Entity entity, Class<T> type)
<T> Optional<T> find(Entity entity, Class<T> type)
<T> T require(Entity entity, Class<T> type)
<T> boolean has(Entity entity, Class<T> type)
<T> T remove(Entity entity, Class<T> type)

List<Entity> query(Class<?>... componentTypes)
List<Entity> entities()
Set<Class<?>> componentTypes()
int componentCount(Class<?> type)
void clear()
```

`query` devuelve una instantánea inmutable. `add` reemplaza. El mundo no es
seguro entre hilos.

### `EntitySystem`

```java
interface EntitySystem extends Module {
    void onFixedStep(World world, StepContext step)
}
```

### `MissingComponentException`

`RuntimeException` con el `Entity` y el tipo que faltaban en el mensaje.

### `MatrixTransform`

```java
record MatrixTransform(Mat4 matrix)
static MatrixTransform from(Transform transform)
```

Componente espacial canónico. Si una entidad tiene `MatrixTransform` y
`Transform`, gana `MatrixTransform`.

### `WorldMatrices`

```java
static Mat4 matrixOf(World world, Entity entity)
static Mat4 interpolatedMatrix(World world, Entity entity, float alpha)
```

Resuelve `MatrixTransform` con fallback a `Transform.toMatrix()`. Devuelve
`null` si la entidad no tiene componente espacial. `interpolatedMatrix` usa
`PreviousTransform` si existe; si no, devuelve la matriz actual.
`MatrixTransform` mantiene la precedencia y no se interpola.

### `PreviousTransform`

```java
final class PreviousTransform {
    PreviousTransform()
    PreviousTransform(Transform source)
    PreviousTransform set(Transform source)
    Transform transform()
}
```

Instantánea del estado anterior de un `Transform`. La crea
`InterpolationSystem`; también se puede añadir a mano.

### `InterpolationSystem`

```java
@EngineModule(id = "interpolation", priority = -1000, autoInstall = false)
final class InterpolationSystem implements EntitySystem
```

Guarda `PreviousTransform` al principio de cada paso fijo. Debe ejecutarse
antes que los sistemas de juego; el renderer interpola con `alpha`.

## Matemática (`mandarina.math`)

### `Vec3`

```java
record Vec3(float x, float y, float z)
static final Vec3 ZERO, ONE, UP
add, sub, scale(float), mul(Vec3), negate, dot, cross,
lengthSquared, length, normalize, lerp(Vec3, float), withY(float),
transformNormal(Mat4 inverseTranspose)
```

### `Vec4`

```java
record Vec4(float x, float y, float z, float w)
static final Vec4 ZERO
xyz(), add, scale, dot
```

### `Mat4`

```java
static Mat4 identity()
static Mat4 translation(Vec3)
static Mat4 basis(Vec3 xAxis, Vec3 yAxis, Vec3 zAxis, Vec3 translation)
static Mat4 scale(Vec3) / scale(float)
static Mat4 rotationX(float radians)
static Mat4 rotationY(float radians)
static Mat4 rotationZ(float radians)
static Mat4 perspective(float fovYRadians, float aspect, float near, float far)
static Mat4 lookAt(Vec3 eye, Vec3 center, Vec3 up)

Mat4 multiply(Mat4 other)
Mat4 inverse()
Mat4 transpose()
Mat4 inverseTranspose()
Vec3 transformPoint(Vec3 point)
Vec3 transformDirection(Vec3 direction)
float get(int row, int column)
float[] toArray()    // column-major
```

### `Transform`

```java
final class Transform {
    public Vec3 position;
    public Vec3 rotation; // Euler, radianes
    public Vec3 scale;
    Transform()
    Transform(Vec3 position)
    Transform(Vec3 position, Vec3 rotation, Vec3 scale)
    Mat4 toMatrix() // T * Ry * Rx * Rz * S
    Transform copy()
    static Transform lerp(Transform from, Transform to, float t)
}
```

`lerp` recorta `t` a `[0, 1]`. La rotación se interpola en Euler componente a
componente.

## Colisión (`mandarina.collision`)

### `Aabb`

```java
record Aabb(Vec3 min, Vec3 max)
static Aabb fromCenter(Vec3 center, Vec3 halfExtents)
Vec3 center()
Vec3 halfExtents()
Vec3 size()
Aabb translated(Vec3 offset)
Aabb expanded(float amount)
Aabb transformed(Mat4 matrix) // AABB mundial conservador
boolean contains(Vec3 point)
boolean intersects(Aabb other)
float[] corners()
```

### `OrientedBox`

```java
static OrientedBox from(Mat4 matrix, Aabb local)
Vec3 center()
Vec3 axisX() / axisY() / axisZ()
Vec3 halfExtents()
OrientedBox translated(Vec3 offset)
Aabb worldBounds()
boolean intersects(OrientedBox other)
Optional<Penetration> penetration(OrientedBox other)
```

### `Penetration`

```java
record Penetration(Vec3 normal, float depth)
```

La normal apunta desde la otra caja hacia esta.

### `BoxCollider`

```java
record BoxCollider(Aabb localBounds, Vec3 offset, int layer, boolean trigger)
static final int DEFAULT_LAYER = 1
BoxCollider(Aabb localBounds)
BoxCollider(Aabb localBounds, int layer)
BoxCollider(Aabb localBounds, Vec3 offset, int layer)
BoxCollider asTrigger()
Aabb offsetBounds()
```

### `Ray` y `RayHit`

```java
record Ray(Vec3 origin, Vec3 direction) // normaliza la dirección
record RayHit(Entity entity, float distance, Vec3 point, Vec3 normal, int layer)
```

### `CollisionWorld`

```java
CollisionWorld(World world)

void rebuild()
void upsert(Entity entity)
void remove(Entity entity)
void add(Entity entity, Mat4 matrix, Aabb localBounds, int layer, boolean trigger)
int colliderCount()

Optional<RayHit> raycast(Vec3 origin, Vec3 direction, float maxDistance, int layerMask)
List<Entity> overlaps(Mat4 matrix, Aabb localBounds, int layerMask)
boolean isGrounded(Mat4 matrix, Aabb localBounds, int layerMask)

MoveResult move(Mat4 bodyMatrix, Aabb bodyLocal, Vec3 delta, MoveSettings settings)
```

### `MoveSettings`

```java
record MoveSettings(float maxSubstep, float stepHeight, int layerMask, int maxIterations)
static final int ALL_LAYERS
static MoveSettings defaults()
static Builder builder()
```

Valores por defecto: `maxSubstep = 0.2`, `stepHeight = 0`, todas las capas,
4 iteraciones.

### `MoveResult`

```java
record MoveResult(Vec3 translation, boolean grounded, Vec3 groundNormal,
                  List<Entity> contacts)
```

### `CollisionModule`

```java
@EngineModule(id = "collision", priority = 5, autoInstall = false)
final class CollisionModule implements FreeStep
```

Crea y registra `CollisionWorld`, y hace `rebuild()` al arrancar.

## Entrada (`mandarina.input`)

Las clases viven en el módulo `render` porque necesitan la ventana GLFW, pero el
paquete no importa LWJGL: el juego solo ve acciones.

### `Key` y `MouseButton`

```java
enum Key { W, A, S, D, SPACE, ESCAPE, LEFT_SHIFT, UP, ... }
int Key.glfwCode()

enum MouseButton { LEFT, RIGHT, MIDDLE }
int MouseButton.glfwCode()
```

Cubren letras, dígitos, flechas, modificadores, teclado numérico y teclas de
función. Para una tecla no listada se puede usar `Window.isKeyDown(int)`.

### `InputMap`

```java
static InputMap.Builder builder()
static InputMap empty()

List<Key> keys(String action)
List<MouseButton> mouseButtons(String action)
boolean has(String action)
Set<String> actions()

Builder bind(String action, Key... keys)
Builder bindMouse(String action, MouseButton... buttons)
InputMap build()
```

Una acción puede tener varias teclas y varios botones. Las llamadas sucesivas
acumulan sin duplicar. El mapa es inmutable.

### `Input`

```java
Input(InputSource source, InputMap map)

boolean isDown(String action)
boolean wasPressed(String action)
float axis(String negative, String positive) // -1, 0 o 1
boolean isKeyDown(Key key)
boolean wasKeyPressed(Key key)
boolean isMouseDown(MouseButton button)
boolean wasMousePressed(MouseButton button)
boolean wasMouseReleased(MouseButton button)
float mouseX() / mouseY()               // coordenadas de framebuffer
float mouseDeltaX() / mouseDeltaY() / scrollDelta()
void setCursorCaptured(boolean captured)
boolean isCursorCaptured()
InputMap map()
```

Consultar una acción que no está en el mapa lanza `IllegalArgumentException`
con la lista de acciones disponibles.

### `InputSource`

```java
boolean isKeyDown(Key key)
boolean wasKeyPressed(Key key)
boolean isMouseDown(MouseButton button)
boolean wasMousePressed(MouseButton button)
boolean wasMouseReleased(MouseButton button)
float mouseX() / mouseY()
float mouseDeltaX() / mouseDeltaY() / scrollDelta()
void setCursorCaptured(boolean captured)
boolean isCursorCaptured()
```

Contrato que implementa `Window`. Permite probar `Input` con una fuente falsa
sin abrir una ventana.

### `InputModule`

```java
@EngineModule(id = "input", priority = 800, autoInstall = false)
final class InputModule implements FreeStep

InputModule()
InputModule(InputMap map)
```

Pide `Window` y registra el servicio `Input` en `onStart`.

## Render (`mandarina.render`)

### `WindowModule`

```java
WindowModule(int width, int height, boolean vsync)
WindowModule(int width, int height, boolean vsync, String title)
```

### `Window`

Implementa `AutoCloseable` e `InputSource`.

```java
Window(int width, int height, String title, boolean vsync)
long handle()
int width()
int height()
void pollEvents()
boolean shouldClose()

boolean isKeyDown(int key) / isKeyDown(Key key)
boolean wasKeyPressed(int key) / wasKeyPressed(Key key)
boolean isMouseDown(int button) / isMouseDown(MouseButton button)
boolean wasMousePressed(int button) / wasMousePressed(MouseButton button)
boolean wasMouseReleased(int button) / wasMouseReleased(MouseButton button)
double cursorX() / cursorY()            // coordenadas de ventana
float mouseX() / mouseY()               // coordenadas de framebuffer (HiDPI)
float mouseDeltaX() / mouseDeltaY() / scrollDelta()
void setCursorCaptured(boolean captured)
boolean isCursorCaptured()

void setTitle(String title)
void endFrame()
void close()
```

`endFrame()` intercambia buffers y limpia teclas pulsadas, botones pulsados,
deltas del ratón y rueda.

### `Camera`

```java
Camera()
Camera(Vec3 position, Vec3 target)
Camera(Vec3 position, Vec3 target, Vec3 up, float fovY, float near, float far)

Vec3 position() / setPosition(Vec3)
Vec3 target() / setTarget(Vec3)
Vec3 up() / setUp(Vec3)
float fovY() / setFovY(float)
float near() / setNear(float)
float far() / setFar(float)
void lookAt(Vec3 position, Vec3 target)
void lookAt(Vec3 target)
Mat4 view()
Mat4 projection(float aspect)
Vec3 forward()
Vec3 right()
```

Cámara genérica en perspectiva. `view()` falla si posición y objetivo
coinciden; `fovY` se expresa en radianes y debe estar en `(0, PI)`.

### `OrbitCameraController`

```java
@EngineModule(id = "camera", priority = 900, autoInstall = false)
final class OrbitCameraController implements FreeStep

OrbitCameraController()
OrbitCameraController(MouseButton orbitButton, float sensitivity)

setTarget(Vec3)
setDistance(float)
setAngles(float yaw, float pitch)
setDistanceLimits(float min, float max)
setEnabled(boolean)
void orbit(float deltaYaw, float deltaPitch)
void zoom(float amount)
Vec3 position() / Vec3 target()
float distance() / yaw() / pitch()
boolean isEnabled()
```

Mantiene el estado de órbita y escribe en `Camera`. Pide `Camera` e `Input` en
`onStart`. Con `setEnabled(false)` queda instalado pero no toca la cámara.

### `FirstPersonCameraController`

```java
@EngineModule(id = "camera-fps", priority = 901, autoInstall = false)
final class FirstPersonCameraController implements FreeStep

FirstPersonCameraController()
FirstPersonCameraController(float sensitivity)

setSensitivity(float)
setMoveSpeed(float)
setEnabled(boolean)
setPosition(Vec3)
setAngles(float yaw, float pitch)
void syncFromCamera()
void move(Vec3 delta)
Vec3 position() / forward() / right()
float yaw() / pitch() / sensitivity() / moveSpeed()
boolean isEnabled()
```

Mira con el ratón. Con `moveSpeed > 0` se desplaza con las acciones `forward`,
`back`, `left` y `right`; con velocidad cero solo orienta la cámara. El pitch
está limitado a ±89°. No resuelve colisión.

### `Renderer3D`

```java
final class Renderer3D implements FreeStep
@EngineModule(id = "render", priority = 1000, autoInstall = false)
```

Dibuja entidades con componente espacial (`MatrixTransform` o `Transform`) y
`MeshRenderer`. Usa `WorldMatrices.interpolatedMatrix(world, entity, alpha)`:
si hay `PreviousTransform`, interpola; si no, dibuja el estado actual. Después
de las mallas dibuja los `Sprite` y, si el servicio `Ui` está publicado, la UI;
por último el overlay de métricas. Precarga los modelos y las texturas de
sprites que ya están en el mundo y mantiene una caché de mallas y texturas GPU.
No crea la ventana.

### `MeshData`

```java
public final class MeshData
static final int VERTEX_FLOATS = 8
static final int POSITION_COMPONENTS = 3
static final int NORMAL_COMPONENTS = 3
static final int UV_COMPONENTS = 2

MeshData(float[] vertices, int[] indices)
MeshData(float[] vertices, int[] indices, boolean hasTexCoords)
static MeshData cube()
static MeshData quad()

float[] vertices()      // copia, intercalado pos3+normal3+uv2
int[] indices()         // copia
int vertexCount()
int indexCount()
int triangleCount()
boolean hasTexCoords()
Vec3 boundsMin()
Vec3 boundsMax()
```

### `Mesh`

```java
Mesh(MeshData data)
static Mesh cube()
void draw()
int vertexCount()
int indexCount()
int triangleCount()
void close()
```

Sube los datos a GPU con VAO/VBO/EBO. La misma `Mesh` se puede dibujar muchas
veces.

### `ObjLoader`

```java
static MeshData load(InputStream input)
static MeshData load(Reader input)
static MeshData loadText(String obj)
```

Subconjunto OBJ: `v`, `vt`, `vn`, `f`, caras de 3+ vértices, índices negativos,
triangulación y deduplicación. Calcula normales faltantes. Lanza
`AssetException` con el número de línea.

### `TextureData`

```java
public final class TextureData
TextureData(int width, int height, byte[] rgba)
int width()
int height()
byte[] rgba()            // copia, orientación OpenGL (fila 0 = abajo)
static TextureData solid(int width, int height, Vec3 color)
```

### `ImageLoader`

```java
static TextureData load(InputStream input)
```

Carga PNG/JPEG/GIF/BMP con `ImageIO`, convierte a RGBA8 y voltea verticalmente.
No toca OpenGL.

### `Texture`

```java
Texture(TextureData data)
int id()
int width()
int height()
void bind(int unit)
void close()
```

Sube RGBA8, genera mipmaps y usa filtrado lineal con `GL_REPEAT`.

### `Model`

```java
record Model(MeshData mesh, TextureData texture)
static final Model CUBE
boolean textured()
```

Modelo compartible; `texture` puede ser `null` para usar blanco.

### `MeshRenderer`

```java
record MeshRenderer(Model model, Vec3 tint)
MeshRenderer(Vec3 color) // cubo unitario con ese color
```

`tint` multiplica el color o la textura; canales en `[0, 1]`.

### `BillboardMode`

```java
enum BillboardMode { FACING_CAMERA, CYLINDRICAL, FIXED }
```

### `Sprite`

```java
record Sprite(TextureData texture, float width, float height,
              Vec3 tint, int layer, BillboardMode mode)

Sprite(TextureData texture, float width, float height)
Sprite withTexture(TextureData texture)
Sprite withTint(Vec3 tint)
Sprite withLayer(int layer)
Sprite withMode(BillboardMode mode)
```

Quad texturizado centrado en la posición de la entidad. `width`/`height` en
unidades de mundo. Las capas mayores se dibujan después; dentro de una capa se
dibuja primero lo más lejano. `FACING_CAMERA` y `CYLINDRICAL` ignoran la
rotación de la transformación.

### `SpriteAnimation`

```java
final class SpriteAnimation

SpriteAnimation(List<TextureData> frames, float framesPerSecond, boolean loop)
List<TextureData> frames()
float framesPerSecond()
boolean loop()
int frameIndex()
TextureData currentFrame()
boolean finished()
void advance(double deltaSeconds)
void reset()
```

Estado de animación por entidad. La lista de fotogramas se puede compartir; el
índice y el tiempo no.

### `SpriteAnimationSystem`

```java
@EngineModule(id = "sprite-animation", priority = 30, autoInstall = false)
final class SpriteAnimationSystem implements EntitySystem
```

Avanza las animaciones a paso fijo y reemplaza la textura del `Sprite` cuando
cambia el fotograma.

### `UiModule`

```java
@EngineModule(id = "ui", priority = 970, autoInstall = false)
final class UiModule implements FreeStep

UiModule()
```

Publica el servicio `Ui` en `onStart` y llama a `Ui.beginFrame(...)` al principio
de cada frame libre. Si existe `Input`, construye el `UiInput`; si no, la UI
queda solo visual. Es opt-in.

### `UiLayoutModule`

```java
@EngineModule(id = "ui-layout", priority = 965, autoInstall = false)
final class UiLayoutModule implements FreeStep

UiLayoutModule()
```

Pide `Window` y recalcula el `UiLayout` cada frame con el tamaño de la ventana.
Si no hay un `UiLayout` registrado, crea uno y lo publica. Es opt-in.

### `Ui`

```java
public final class Ui

Ui()
void beginFrame(UiInput input)
void clear()

UiLayer layer()
void layer(UiLayer layer)
UiStyle style()
void style(UiStyle style)

void modal(boolean modal)
boolean modal()
boolean wantsMouse()
boolean wantsKeyboard()

Optional<UiId> focusedId()
boolean isFocused(UiId id)
boolean isHovered(UiId id)
void focus(UiId id)
void clearFocus()

void text(String text, float x, float y, float scale, Vec4 color)
void text(String text, Anchor anchor, float offsetX, float offsetY,
          float scale, Vec4 color)
void textCentered(String text, UiRect rect, float scale, Vec4 color)

void rect(float x, float y, float width, float height, Vec4 color)
void rect(UiRect rect, Vec4 color)
void rect(Anchor anchor, float offsetX, float offsetY,
          float width, float height, Vec4 color)
void border(UiRect rect, Vec4 color, float thickness)

void image(TextureData texture, float x, float y, float width, float height)
void image(TextureData texture, float x, float y, float width, float height, Vec4 tint)
void image(TextureData texture, Anchor anchor, float offsetX, float offsetY,
           float width, float height, Vec4 tint)

UiInteraction interact(UiId id, UiRect rect)
UiInteraction interact(UiId id, UiRect rect, boolean enabled)

boolean button(UiId id, UiRect rect, String label)
boolean button(UiId id, UiRect rect, String label, UiStyle style, boolean enabled)
boolean toggle(UiId id, UiRect rect, String label, boolean value)
float slider(UiId id, UiRect rect, float value, float min, float max)
void progressBar(UiRect rect, float value, float min, float max)
void panel(UiRect rect, UiStyle style)

boolean isEmpty()
int commandCount()
```

UI inmediata en píxeles, origen arriba a la izquierda. Las órdenes se guardan
por capa y se dibujan en orden de capa y de inserción. El texto se convierte a
mayúsculas y usa la fuente bitmap 5x7. `scale`, tamaños y colores se validan al
construir la orden.

`beginFrame` limpia órdenes, captura el `UiInput` y procesa Tab/Shift+Tab. Los
widgets usan `UiId` para conservar hover, foco y arrastre. `modal(true)` captura
ratón y teclado; `wantsMouse()`/`wantsKeyboard()` permiten al juego ignorar la
entrada. Un clic se dispara al soltar el botón dentro del rectángulo.

### `UiId`

```java
record UiId(String value)
static UiId of(String value)
```

Identidad estable de un widget entre frames. No puede estar vacía.

### `UiRect`

```java
record UiRect(float x, float y, float width, float height)

float right() / bottom() / centerX() / centerY()
boolean contains(float x, float y)
UiRect inset(UiInsets padding) / inset(float amount)
UiRect translate(float dx, float dy)
UiRect withSize(float width, float height)
```

Rectángulo inmutable en píxeles. `contains` excluye el borde derecho e inferior.

### `UiInsets`

```java
record UiInsets(float top, float right, float bottom, float left)
static UiInsets NONE
static UiInsets all(float amount)
static UiInsets symmetric(float horizontal, float vertical)
static UiInsets of(float top, float right, float bottom, float left)
float horizontal() / vertical()
```

### `UiSize`

```java
sealed interface UiSize
static UiSize fixed(float pixels)
static UiSize percent(float fraction) // [0, 1]
static UiSize fill()
```

Tamaño de un nodo de layout. `fill` reparte el espacio restante.

### `UiAlign`

```java
enum UiAlign { START, CENTER, END, STRETCH }
```

Alineación en el eje transversal de una columna o fila.

### `UiLayout`

```java
public final class UiLayout

UiLayout()
void clear()
boolean isEmpty()
UiRect viewport()
void compute(float viewportWidth, float viewportHeight)
UiRect rect(String id)
Optional<UiRect> find(String id)

Panel panel(String id, Anchor anchor, float width, float height)
Panel panel(String id, Anchor anchor, float width, float height, UiInsets padding)
Panel panel(String id, Anchor anchor, UiSize width, UiSize height,
            UiInsets padding, float offsetX, float offsetY)
```

Árbol retenido de geometría. Los constructores anidados son:

```java
Panel.padding(UiInsets)
Panel.rect()
Panel.column(String id, float gap)
Panel.row(String id, float gap)
Panel.slot(String id)

Column.gap(float) / align(UiAlign) / padding(UiInsets) / rect()
Column.slot(String id, float height)
Column.slot(String id, UiSize height)
Column.slot(String id, UiSize height, UiSize width)
Column.space(float height)
Column.column(...) / row(...)

Row.gap(float) / align(UiAlign) / padding(UiInsets) / rect()
Row.slot(String id, float width)
Row.slot(String id, UiSize width)
Row.slot(String id, UiSize width, UiSize height)
Row.space(float width)
Row.row(...) / column(...)
```

`compute` calcula anclas, padding, gaps, tamaños fijos, porcentajes y `fill`.
`rect(id)` falla si el id no existe o si todavía no se llamó a `compute`.

### `UiInput`

```java
record UiInput(float mouseX, float mouseY,
               boolean mouseDown, boolean mousePressed, boolean mouseReleased,
               boolean leftPressed, boolean rightPressed,
               boolean upPressed, boolean downPressed,
               boolean tabPressed, boolean shiftDown,
               boolean enterPressed, boolean spacePressed,
               boolean cursorCaptured)
static UiInput NONE
```

Instantánea de entrada que consume `Ui.beginFrame`. La construye `UiModule` a
partir de `Input`.

### `UiInteraction`

```java
record UiInteraction(UiId id, boolean hovered, boolean pressed,
                     boolean held, boolean released, boolean clicked,
                     boolean focused)
boolean active()
```

Resultado de `Ui.interact`. `active()` es `pressed || held`.

### `UiStyle`

```java
record UiStyle(Vec4 background, Vec4 backgroundHover, Vec4 backgroundPressed,
               Vec4 border, Vec4 borderFocused,
               Vec4 text, Vec4 textDisabled,
               float borderWidth, float textScale)
static UiStyle defaults()
```

Colores y medidas de botones, toggles, sliders y barras. Todos los colores están
en `[0, 1]`.

### `UiLayer`

```java
enum UiLayer {
    BACKGROUND, DEFAULT, HUD, MENU, OVERLAY
}
```

Orden de dibujo de menor a mayor. `MENU` queda por encima de `HUD`.

### `Anchor`

```java
enum Anchor {
    TOP_LEFT, TOP_CENTER, TOP_RIGHT,
    CENTER_LEFT, CENTER, CENTER_RIGHT,
    BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT
}
```

El offset se suma a la posición base del ancla. En las anclas derecha/inferior,
un offset negativo deja margen hacia el interior; en `CENTER`, `(0, 0)` centra.

### `Assets`

```java
Assets()
Assets(AssetSource source)
AssetSource source()
MeshData mesh(String path)
TextureData texture(String path)
Model model(String meshPath)
Model model(String meshPath, String texturePath)
```

Carga y cachea en CPU. Lanza `AssetException` con la ruta y la causa si algo
falla. El origen por defecto es el classpath.

### `AssetSource`

```java
interface AssetSource
InputStream open(String path) throws IOException
String describe()

ClasspathAssetSource()
ClasspathAssetSource(String prefix)

FileAssetSource(Path root)
```

`FileAssetSource` resuelve rutas dentro de una carpeta y rechaza `..`.

### `AssetException`

`EngineException` para recursos faltantes, OBJ inválidos o imágenes no
soportadas.

### `ShaderProgram`

```java
ShaderProgram(String vertexSource, String fragmentSource)
void use()
void set(String name, Mat4 matrix)
void set(String name, Vec3 vector)
void set(String name, float value)
void set2f(String name, float x, float y)
void set(String name, int value)
void close()
```

### `TextOverlay`

```java
TextOverlay()
void draw(int width, int height, List<String> lines)
void close()
```

### `GlException`

`RuntimeException` para fallos de GLFW/OpenGL/shaders.

## Procesador (`mandarina.processor`)

```java
final class EngineModuleProcessor extends AbstractProcessor
static final String REGISTRY_PACKAGE = "mandarina.registryPackage"
static final String DEFAULT_REGISTRY_PACKAGE = "mandarina.registry"
```

Genera `<paquete>.MandarinaRegistry` con:

```java
public static void install(Engine engine)
```

## Reglas de compatibilidad

- La API pública de esta versión es la descrita arriba.
- Los campos públicos de `Transform` son mutables a propósito: los sistemas
  actualizan posición y rotación sin crear un objeto por componente.
- `World`, `Engine` y `EngineConfig` no son serializables.
- No hay garantía de compatibilidad binaria entre versiones; el proyecto está en
  `0.1.0`.
