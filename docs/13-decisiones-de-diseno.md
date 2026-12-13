# Decisiones de diseño

Este capítulo registra las decisiones que más forma dan al motor, las
alternativas que se descartaron y el coste de cada elección.

## 1. Un solo bucle

**Decisión:** módulos y sistemas comparten una lista ordenada por prioridad.

**Alternativa descartada:** dos bucles (motor y juego) o un scheduler dentro del
`World`.

**Motivo:** intercambiar cualquier pieza es la misma operación, y el orden es
visible en un solo lugar.

**Coste:** un sistema ECS y un módulo de ventana compiten por la misma escala de
prioridades; hay que elegir valores con criterio.

## 2. Cadencia por interfaz, no por anotación

**Decisión:** `FixedStep`, `FreeStep` y `EntitySystem`; la anotación solo lleva
id, prioridad y `autoInstall`.

**Alternativa descartada:** `@EngineModule(frequencyHz, fixedStepSeconds,
maxCatchUpSteps, ...)`.

**Motivo:** la cadencia es comportamiento, no metadato. Una anotación con cinco
números numéricos era fácil de configurar mal y difícil de leer. El tope de
recuperación y el paso fijo son globales del bucle, no de cada módulo.

**Coste:** una clase que quisiera dos cadencias necesita dos piezas o una
decisión explícita; el motor lo prohíbe para que un tier tenga un solo
significado.

## 3. Misma prioridad = paralelo

**Decisión:** las piezas de un tier pueden correr a la vez; el motor espera a
todo el tier antes del siguiente.

**Alternativa descartada:** paralelismo opt-in por anotación o por API.

**Motivo:** la prioridad ya expresa intención. Si dos piezas comparten prioridad,
el autor está diciendo "pueden ir juntas"; si no, les da prioridades distintas.

**Coste:** dos sistemas del mismo tier que comparten datos producen una carrera
que el motor no detecta. La documentación lo repite y las métricas ayudan a
diagnosticar, pero no hay detector.

## 4. Tier de una pieza en el hilo del bucle

**Decisión:** un tier con una sola pieza se ejecuta en el hilo que llama a
`tick`; dos o más van a workers.

**Alternativa descartada:** enviar todo al pool y hacer que el renderer se
"fije" al hilo principal con una anotación.

**Motivo:** resuelve OpenGL sin excepciones ni metadatos nuevos. El renderer va
solo en la prioridad 1000 y por construcción corre en el hilo correcto.

**Coste:** si alguien añade otra pieza a la prioridad 1000, el renderer deja de
estar solo y el contexto GL puede acabar en otro hilo. Es una regla que hay que
conocer; está documentada y visible en la demo.

## 5. Render fuera del núcleo

**Decisión:** `render` es un módulo de Gradle separado; `engine` no depende de
LWJGL.

**Alternativa descartada:** meter LWJGL en `engine` para simplificar el build.

**Motivo:** el bucle, el ECS y las métricas se pueden usar en headless, en un
servidor o en una práctica sin ventana. Además demuestra que el render es una
pieza instalable, no el centro del motor.

**Coste:** un módulo de Gradle más y dos artefactos que coordinar.

## 6. Sin escaneo de classpath

**Decisión:** el procesador de anotaciones genera un registro en compilación; el
arranque llama a `MandarinaRegistry.install(engine)`.

**Alternativa descartada:** recorrer `java.class.path` y hacer `Class.forName`.

**Motivo:** el escaneo era lento, frágil al empaquetar y tenía un modo de fallo
silencioso (un módulo fuera del prefijo simplemente no existía). El registro
generado usa `new` directo, sin reflexión de descubrimiento, y falla en
compilación si una pieza está mal.

**Coste:** hay que configurar el procesador y el paquete del registro por módulo
de Gradle. Las piezas con dependencias de constructor se instalan a mano.

## 7. Servicios tipados

**Decisión:** `EngineServices` con `register`/`require`/`find`.

**Alternativa descartada:** un `Map<Class<?>, Object>` global con `get`.

**Motivo:** `require` falla con un mensaje que dice qué falta y qué hay; no hay
`null` silencioso. El registro es explícito y se puede listar.

**Coste:** sigue siendo un service locator; para dependencias obligatorias se
recomienda el constructor y la instalación manual.

## 8. ECS de mapa por tipo

**Decisión:** un almacén por tipo de componente, indexado por id de entidad.

**Alternativa descartada:** arquetipos o componentes en un array por entidad.

**Motivo:** es fácil de leer, de depurar y de explicar; para cientos o miles de
entidades es suficiente.

**Coste:** las consultas recorren todas las entidades; no hay optimización por
combinación de componentes. Si el perfil lo pide, se puede añadir un índice sin
cambiar la API.

## 9. Consultas como instantáneas

**Decisión:** `query` devuelve una lista inmutable de entidades.

**Alternativa descartada:** iteradores vivos que reflejan cambios del mundo.

**Motivo:** se puede destruir o modificar durante el recorrido sin
`ConcurrentModificationException` ni resultados a medio construir.

**Coste:** una asignación por consulta y la posibilidad de iterar una entidad que
murió durante el frame; el sistema debe comprobar `isAlive` si destruye.

## 10. Matemática propia

**Decisión:** `Vec3`, `Vec4`, `Mat4` y `Transform` en el núcleo, sin JOML.

**Alternativa descartada:** JOML, la opción habitual en LWJGL.

**Motivo:** el motor necesita muy poco; una dependencia menos y material
didáctico. Los tests numéricos cubren lo que usa el renderer.

**Coste:** hay que mantener y probar la matemática; si el proyecto crece, JOML se
puede adoptar adaptando `Transform` y el renderer.

## 11. Nativos para Linux y Windows

**Decisión:** el módulo `render` declara los nativos de LWJGL para ambos
sistemas en el classpath de runtime.

**Motivo:** el mismo `distZip` arranca en los dos sin elegir a mano; no hay
código específico de plataforma.

**Coste:** el artefacto pesa más. macOS queda fuera de esta versión, aunque añadir
sus clasificadores es mecánico.

## 12. Errores de módulo: desactivar y seguir

**Decisión:** una `Exception` en una actualización desactiva ese módulo; el resto
sigue. Un `Error` sale del bucle, pero `run()` ejecuta `stop()` en `finally`.

**Alternativa descartada:** abortar todo ante la primera excepción.

**Motivo:** un fallo en un sistema no debe apagar la ventana ni impedir que los
demás se apaguen ordenadamente. El módulo fallido recibe su `onStop`.

**Coste:** el motor sigue con un estado potencialmente incompleto; el log y las
métricas de fallos son la señal. Es una decisión para una herramienta de curso,
no para un servidor de producción.

## 13. Assets en CPU, GPU aparte

**Decisión:** `MeshData` y `TextureData` son datos puros; `Mesh` y `Texture` son
recursos de GPU que crea el renderer.

**Alternativa descartada:** que las entidades guarden directamente objetos de
OpenGL.

**Motivo:** los modelos se pueden cargar y probar sin ventana, la demo puede
poblarse antes de `engine.run()` y la carga GPU queda confinada al hilo del
renderer.

**Coste:** hay una caché y una copia de datos entre CPU y GPU; para modelos
grandes hay que decidir cuándo liberar la copia CPU.

## 14. OBJ e ImageIO

**Decisión:** OBJ para mallas y `ImageIO` para PNG/JPEG/GIF/BMP.

**Alternativas descartadas:** glTF (más complejo, JSON + buffers), Assimp
(nativos y API grande), `stb_image` (una dependencia más).

**Motivo:** OBJ es texto y se explica en el curso; `ImageIO` viene con el JDK y
no añade nativos. La demo tiene un crate OBJ con UV y un checker PNG reales.

**Coste:** no hay materiales `.mtl`, animación ni PBR; en un runtime `jlink` hay
que incluir `java.desktop`.

## 15. Caché por identidad

**Decisión:** el renderer usa `IdentityHashMap<MeshData, Mesh>` y
`IdentityHashMap<TextureData, Texture>`, y `Assets` cachea por ruta.

**Alternativa descartada:** subir una malla por entidad.

**Motivo:** varias entidades comparten el mismo `Model` y se dibujan con una sola
malla y una sola textura.

**Coste:** no hay liberación por entidad; las GPU resources viven hasta `onStop`.
Para una demo es suficiente; un juego grande necesitaría refcounts.

## 16. Sin recarga de clases

**Decisión:** se añaden y quitan instancias en caliente, pero no se recargan
clases.

**Alternativa descartada:** classloader aislado y recarga de bytecode.

**Motivo:** el 90% del valor de "caliente" para el curso está en intercambiar
sistemas y módulos sin reiniciar; la recarga de clases añade una complejidad que
no se justifica en la primera versión.

**Coste:** para cambiar el código de una pieza hay que recompilar y reiniciar.

## 17. Documentación en español, código en inglés

**Decisión:** identificadores y API en inglés; Javadoc, manual, logs y mensajes
de error en español.

**Motivo:** el código sigue las convenciones habituales de Java y el material del
curso se lee en español.

**Coste:** hay que mantener dos registros; los mensajes de error en español no
coinciden con las búsquedas en inglés de la documentación de Java/LWJGL.

## 18. Matriz como fuente espacial

**Decisión:** `MatrixTransform` es el componente espacial canónico; `Transform`
queda como atajo de compatibilidad. El renderer y la colisión resuelven con
`WorldMatrices`, y `MatrixTransform` gana si ambos existen.

**Alternativas descartadas:** quedarse solo con posición/rotación/escala, o
guardar la matriz solo dentro de la colisión.

**Motivo:** el consumidor puede tener matrices de animación, jerarquías o un
editor, y el visual y la colisión deben usar exactamente la misma. Sin dos
fuentes de verdad no hay desincronización entre lo que se ve y lo que choca.

**Coste:** hay dos componentes espaciales durante la transición. La regla de
precedencia está documentada y la demo sigue usando `Transform`.

## 19. AABB local + matriz, no AABB mundial

**Decisión:** la caja de colisión es un AABB local transformado a un OBB en el
mundo. Broadphase con AABB mundial, narrowphase con SAT, raycast con la inversa.

**Alternativa descartada:** transformar las 8 esquinas y colisionar con el AABB
que las contiene.

**Motivo:** una caja rotada debe bloquear y recibir rayos donde realmente está.
El AABB conservador produce paredes invisibles y golpes en el aire.

**Coste:** SAT, MTV y resolución de movimiento son más código y más tests. Para
matrices con shear el OBB es aproximado; el raycast por inversa sigue exacto.

## 20. Entrada por acciones y cámara desacoplada

**Decisión:** el juego consulta acciones (`"forward"`, `"jump"`) definidas en un
`InputMap`; `Window` implementa `InputSource` y traduce GLFW una sola vez. La
cámara es genérica (posición, objetivo, FOV) y `OrbitCameraController` es una
pieza separada que mantiene el estado de órbita.

**Alternativas descartadas:** leer códigos de GLFW desde la lógica del juego, o
dejar la órbita dentro de `Camera` como en la primera demo.

**Motivo:** cambiar teclas no debe tocar sistemas; una vista en primera persona
puede escribir en `Camera` sin arrastrar yaw/pitch/distancia. Además, las
acciones y la cámara se pueden probar sin abrir ventana con un `InputSource`
falso.

**Coste:** una capa más (`InputMap`) y dos objetos (`Camera` y controlador) donde
antes había uno. El módulo de entrada sigue dentro de `render` porque necesita la
ventana, pero su paquete no importa LWJGL.

## 21. Publicación Maven y composite build

**Decisión:** `engine`, `processor`, `render` y `collision` publican con
`maven-publish` (JAR, sources y javadoc). El consumidor puede usar
`includeBuild` o `publishToMavenLocal` con coordenadas
`mandarina:<módulo>:0.1.1`.

**Alternativa descartada:** copiar JARs a mano o depender de rutas relativas a
`build/libs`.

**Motivo:** el juego Doomlike vivirá en otro repositorio. Una coordenada estable
permite compilar contra el motor sin duplicar código y sin romper el build del
consumidor cada vez que cambia una ruta interna.

**Coste:** hay que versionar los artefactos y recordar que el consumidor necesita
`annotationProcessor 'mandarina:processor:0.1.1'` para generar su registro.

## 22. Interpolación opt-in y dos cámaras intercambiables

**Decisión:** la interpolación de render se activa instalando
`InterpolationSystem`; sin él, el renderer dibuja el estado actual. La cámara en
primera persona es un controlador separado de la orbital, y ambos se pueden
habilitar o deshabilitar sin quitarlos del motor.

**Alternativas descartadas:** interpolar siempre y para todo el mundo, o meter
yaw/pitch en `Camera` y convertirla otra vez en una cámara orbital con más
campos.

**Motivo:** la interpolación añade estado y una prioridad reservada; no todos los
juegos la necesitan. Tener dos controladores permite alternar órbita y primera
persona sin duplicar la lógica de `Camera` ni el renderer.

**Coste:** conviene que solo un controlador esté habilitado a la vez. La
interpolación solo funciona con `Transform` y con sistemas que corran después de
la prioridad `-1000`; las matrices arbitrarias quedan fuera.

## 23. Sprites dentro del renderer, animación como sistema

**Decisión:** los sprites se dibujan en una pasada interna de `Renderer3D`, con
un quad compartido y su propio shader. La animación es un `EntitySystem` opt-in
que reemplaza la textura del `Sprite` cuando cambia el fotograma.

**Alternativas descartadas:** un módulo `SpriteRenderer` independiente que
compita por el swap de buffers, o guardar los fotogramas dentro del componente
`Sprite`.

**Motivo:** un solo renderer conserva el orden de estados OpenGL y el swap. La
animación separada permite compartir la lista de fotogramas entre entidades y
mantener el estado mutable por entidad.

**Coste:** no hay batching por textura ni atlas; cada sprite es una llamada de
dibujo. Es suficiente para la demo y deja el camino abierto a un pase por lotes.

## 24. UI inmediata con comandos por frame

**Decisión:** la UI es inmediata. `Ui` acumula órdenes de texto, rectángulo e
imagen en capas; `UiModule` las limpia al principio de cada frame y
`Renderer3D` las dibuja en una pasada interna después de los sprites.

**Alternativas descartadas:** un árbol de widgets retenido con eventos, o un
módulo `UiRenderer` independiente que compita por el swap de buffers.

**Motivo:** para HUD, menús y depuración, reconstruir la UI cada frame elimina
estado duplicado y problemas de sincronización. Mantener el pase dentro del
renderer conserva el orden de OpenGL y el intercambio de buffers; `UiModule`
solo reserva la prioridad y publica el servicio.

**Coste:** la fuente es bitmap 5x7 y el texto se dibuja píxel a píxel, así que no
sirve para párrafos largos. El estado de interacción (foco, hover, arrastre) sí
se conserva entre frames aunque las órdenes se reconstruyan.

## 25. Layout como módulo del bucle

**Decisión:** el layout es un árbol de geometría retenido (`UiLayout`) que
`UiLayoutModule` recalcula en una fase libre (prioridad 965). El consumidor
construye o actualiza el árbol antes de esa prioridad y luego dibuja e
interactúa con `layout.rect(id)`. La UI no guarda widgets en el árbol.

**Alternativas descartadas:** resolver el layout a mano con un `UiStack` en el
consumidor, o un árbol de widgets retenido que también dibuje y gestione eventos.

**Motivo:** el motor ya está organizado en módulos y prioridades; un paso de
layout encaja sin tocar el bucle. Separar geometría de dibujo mantiene la UI
inmediata, evita estado de widgets duplicado y permite calcular el layout sin
OpenGL ni ventana en los tests.

**Coste:** el consumidor debe colocar la actualización del árbol antes de 965, o
aceptar un frame de latencia. El subconjunto de layout es deliberadamente
pequeño: panel, columna, fila, `fixed`, `percent`, `fill`, padding, gap y
alineación; no hay grid, wrap ni widgets interactivos retenidos.

## Pendientes razonables

- Índice de consultas si el perfil lo pide.
- Carga de glTF, materiales `.mtl` y más luces.
- Instancing, atlas de sprites y batching por textura.
- Campos de texto, recorte con scroll y navegación con gamepad.
- Atlas de fuente y texto multilínea.
- Liberación de assets por escena.
- macOS y empaquetado de la distribución por plataforma.
- Un detector de accesos concurrentes al `World` en modo debug.
- Recarga de clases, solo si el curso la necesita de verdad.
