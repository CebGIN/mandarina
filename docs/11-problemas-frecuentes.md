# Problemas frecuentes

## Build

### `release version 21 not supported`

El `JAVA_HOME` apunta a un JDK 17 y el build no encontró el toolchain 21. El
proyecto configura un toolchain 21 y el resolvedor Foojay lo descarga si falta.
Comprueba:

- Que el primer build tenga conexión (la descarga del JDK 21 ocurre una vez).
- `./gradlew -q javaToolchains` para ver los JDK detectados.
- Si trabajas sin red, instala un JDK 21 y define `JAVA_HOME` o
  `org.gradle.java.installations.paths`.

No hace falta cambiar el `release` del proyecto a 17: el toolchain mantiene el
bytecode y la API en 21 aunque Gradle arranque con el JDK 17 del sistema.

## Arranque y ventana

### `No se pudo inicializar GLFW`

No hay servidor gráfico accesible. En Linux puede faltar `DISPLAY`, o estar en
una sesión SSH sin X11 forwarding. Soluciones:

- Ejecuta en una sesión gráfica.
- Usa `--headless` para el bucle sin ventana.
- En CI, `xvfb-run ./gradlew :demo:run --args='--frames 60'`.

### `No se pudo crear la ventana OpenGL 3.3`

GLFW arrancó, pero no pudo crear un contexto core 3.3. Causas típicas:

- Driver OpenGL antiguo o genérico (mesa software incompleto).
- Sesión remota sin aceleración.
- Windows sin drivers del fabricante.

Comprueba `glxinfo`/`glxgears` en Linux o los drivers en Windows. Como último
recurso, `--headless`.

### La ventana se abre pero no se ve nada

- ¿Está `render` activo? `--list`.
- ¿Se pasó `--disable render` o `--disable window`?
- ¿El renderer falló en `onStart`? Revisa el log: el motor lo desactiva y sigue.
- ¿El mundo tiene entidades con `Transform` y `MeshRenderer`?
- ¿La cámara está mirando al objetivo? Revisa `OrbitCameraController.setTarget`
  o `Camera.lookAt`.

### `WARNING: ... restricted method ... --enable-native-access`

Es un aviso de JDK 24+ por LWJGL usando JNI. No impide ejecutar. En JDK 25 se
puede silenciar con:

```bash
JAVA_TOOL_OPTIONS=--enable-native-access=ALL-UNNAMED ./gradlew :demo:run
```

El proyecto fija API 21; el aviso depende del JDK que ejecute, no del código.

## Configuración

### `La configuración menciona módulos que no existen`

Un `--disable`, `--enable` o `--priority` usa un id que no se instaló. El error
lista los ids conocidos. Causas:

- Typo en el id.
- La pieza tiene `autoInstall = false` y no se instaló a mano.
- El registro generado no incluye esa pieza (¿paquete mal configurado?).

### `La prioridad X mezcla módulos de paso fijo y libres`

Dos piezas con la misma prioridad declaran cadencias distintas. Cambia una
prioridad en la anotación o con `--priority id=N`. La regla existe para que
"misma prioridad = paralelo" signifique una sola cosa.

### `Ya hay un módulo con id`

Dos instancias con el mismo `@EngineModule(id = ...)`. Los ids son únicos por
motor. Revisa el registro generado y las instalaciones manuales.

### El flag no hace nada

Los flags desconocidos son error, no se ignoran. Si el flag es válido pero la
pieza no existe, falla `validateConfiguration`. Si el flag es válido y la pieza
existe, revisa `--list` para ver prioridad y estado.

## Módulos

### Un módulo no se ejecuta nunca

1. `--list`: ¿está instalado y activo?
2. ¿Está en pausa? Los `FixedStep` no avanzan; los `FreeStep` sí.
3. ¿Su prioridad mezcla cadencia? El motor habría fallado.
4. ¿Se desactivó por una excepción? Busca `lanzó una excepción` en el log.
5. ¿Es un `FixedStep` y el frame no acumula suficiente tiempo? Con `fixedStep =
   1/60` y un `tick(0.001)`, puede pasar varios frames sin paso.
6. ¿La configuración lo desactivó? `--disable`.

### `no implementa FixedStep, FreeStep ni EntitySystem`

La clase tiene `@EngineModule` pero no declara cadencia. Implementa una de las
tres interfaces.

### `no puede ser de paso fijo y libre a la vez`

Una clase implementa `FixedStep` y `FreeStep`. Elige una. Un `EntitySystem` ya
es de paso fijo; no lo combines con `FreeStep`.

### `No hay servicio registrado para...`

Falta un `services.register(...)` o el módulo que lo registra arranca después.
El mensaje enumera los servicios disponibles. El orden de arranque es por
prioridad; `WindowModule` (0) registra `Window` antes de que el renderer (1000)
lo pida.

### El procesador no genera el registro

- ¿El módulo de Gradle tiene `annotationProcessor project(':processor')`?
- ¿Se pasó `-Amandarina.registryPackage=...`?
- ¿La clase es pública, concreta, de nivel superior y con constructor público
  sin argumentos?
- ¿Tiene `autoInstall = false`? Entonces no se genera: es manual.
- ¿Dos módulos de Gradle usan el mismo paquete de registro? Las clases generadas
  colisionan.

### `cannot find symbol: MandarinaRegistry`

El registro no se generó o el paquete configurado no coincide con el import.
Revisa la salida de compilación; el procesador avisa cuando genera el registro.

## ECS

### `La entidad ... no está viva`

Se usa una `Entity` después de `destroy`, o se construyó a mano con un id que no
existe. Usa `world.isAlive(entity)` antes de operar, o guarda la entidad viva.

### El componente no aparece

- Se añadió con un tipo distinto del que se consulta (`add(e, Position.class,
  ...)` vs `get(e, Posicion.class)`).
- La entidad se destruyó y el id se recicló con otra generación.
- Se consulta una interfaz, pero se registró la clase concreta.

El tipo es la clave exacta. Para interfaces, usa la sobrecarga con `Class<T>`.

### Consultar mientras se modifica

`query` devuelve una instantánea: puedes destruir o añadir componentes durante
el bucle. Lo que no debes hacer es asumir que las entidades de la lista siguen
vivas; comprueba con `isAlive` si el sistema destruye.

## Bucle

### El juego va a tirones

- Mide con el overlay o `Metrics.snapshot()`.
- Un frame demasiado largo descarta tiempo y avisa; sube `--max-steps` o baja el
  coste por frame.
- El render libre puede ir más rápido que la simulación; sin interpolación, los
  objetos se mueven a saltos de `fixedStep`. Usa `alpha` si necesitas suavizar.
- En headless sin `--hz`, el bucle corre lo más rápido posible; no es una medida
  de rendimiento real.

### `--frames` no termina

- ¿Se pasó un valor negativo distinto de `-1`? La configuración lo rechaza.
- ¿El motor está en pausa? Los frames siguen contando; debería terminar.
- ¿Se llamó a `run()` sin límite y nadie pide apagado? Es el comportamiento
  normal: `run()` bloquea hasta `requestShutdown`.

### El módulo que falló sigue en la lista

Queda instalado pero desactivado; `listModules()` lo muestra con
`enabled = false` hasta que se quite. Es intencional: conserva el id y permite
ver qué falló, y su `onStop` se ejecuta al apagar.

## Assets

### `No se encontró el recurso de classpath`

La ruta no existe bajo `src/main/resources`. Recuerda:

- La ruta lógica empieza por `assets/` en la demo.
- Usa `/`, no `\`.
- El archivo debe estar en el módulo de Gradle que lo carga o en su classpath.
- En `demo`, los recursos van en `demo/src/main/resources/assets/...`.

### `No se pudo interpretar el OBJ`

El mensaje incluye la línea. Causas típicas:

- Índice de cara fuera de rango.
- Cara con menos de 3 vértices.
- `f` con formato raro (`4/5/6/7`).
- Archivo vacío o solo comentarios.

### `El archivo no es una imagen soportada`

`ImageIO` no reconoce el contenido. Comprueba que el archivo no sea un SVG, un
WebP o un PNG corrupto. Formatos soportados en esta versión: PNG, JPEG, GIF y BMP.

### La textura se ve como un color plano

El OBJ no tiene coordenadas `vt`, o las caras no las usan. `Assets` emite un
aviso `no tiene coordenadas UV`. Añade `vt` y usa `v/vt` o `v/vt/vn` en las caras.

### La textura se ve al revés

`ImageLoader` voltea la imagen para que la fila 0 sea la inferior, como OpenGL.
Si tu textura fue exportada con un convenio distinto, revisa las UV del OBJ. No
cambies el volteo global sin comprobar todos los modelos.

### `ImageIO` no está disponible en un runtime mínimo

El proyecto usa el JDK completo. Si generas un runtime con `jlink`, incluye el
módulo `java.desktop`.

### Cambiar assets sin recompilar

Usa `new Assets(new FileAssetSource(Path.of("mis-assets")))` y ejecuta la demo
desde una carpeta que contenga esos archivos. `FileAssetSource` rechaza salir de
la raíz con `..`.

## Colisión

### Una entidad con `BoxCollider` no colisiona

Revisa que tenga `MatrixTransform` (o `Transform`) y que el `CollisionWorld` se
haya reconstruido:

```java
collision.rebuild();
```

Si cargaste o moviste una entidad después, llama a `collision.upsert(entity)`.
Comprueba que la capa esté incluida en `layerMask` y que no sea un trigger si
esperas que bloquee.

### El jugador atraviesa paredes

- `maxSubstep` demasiado grande para la velocidad.
- La pared no tiene `BoxCollider` o está en otra capa.
- El cuerpo se mueve cambiando `Transform` sin llamar a `CollisionWorld.move`.
- La matriz de la pared no está actualizada (`upsert` después de moverla).

### El jugador se queda pegado a una pared

La resolución por MTV puede dejar contacto persistente. Revisa que el movimiento
se aplique con `moveAndSlide` y no sumando `delta` a mano. Si el cuerpo empieza
penetrado, `move` intentará sacarlo, pero es mejor no colocar el spawn dentro
de geometría.

### La caja rotada bloquea donde no hay geometría

Si usas solo el AABB mundial, una caja rotada ocupa más de lo que debería.
`CollisionWorld` usa OBB; comprueba que la entidad tenga `MatrixTransform` y no
una matriz aplanada a traslación.

### `stepHeight` no sube el escalón

- El escalón es más alto que `stepHeight`.
- El collider no es sólido o está en otra capa.
- No hay espacio libre por encima del escalón para el cuerpo.
- El cuerpo no está intentando avanzar horizontalmente.

## Entrada y cámara

### `No hay un servicio registrado para mandarina.input.Input`

Falta `InputModule` o se instaló después de los controles:

```java
engine.install(new WindowModule(...));
engine.install(new InputModule(inputMap)); // prioridad 800
engine.install(new OrbitCameraController());
```

`InputModule` necesita `Window`; instálalo en modo con ventana, nunca en
`--headless`.

### `La acción 'forward' no está definida en el InputMap`

El nombre consultado no coincide con ninguno de los `bind`. Revisa mayúsculas y
puntos. El mensaje de la excepción lista las acciones disponibles.

### `La cámara no gira`

- `OrbitCameraController` necesita el botón pulsado; por defecto el izquierdo.
- Comprueba que hay un `InputModule` y que el controlador se instaló después del
  módulo de ventana.
- Si cambiaste el mapa de acciones, el controlador de órbita no usa acciones:
  usa el botón configurado en su constructor.

### `La cámara da un salto al capturar el cursor`

Es normal en el primer frame: al cambiar de modo se descarta el primer delta.
Si el salto ocurre después, revisa que no estés alternando
`setCursorCaptured(true/false)` cada frame.

### `No se puede instalar camera: id duplicado`

`OrbitCameraController` usa el id `camera` y `FirstPersonCameraController` usa
`camera-fps`. No instales dos veces el mismo controlador. La demo usa `orbit`
para su sistema de cubos y `camera-mode` para alternar las cámaras.

### La cámara en primera persona no se mueve

- `FirstPersonCameraController` necesita `moveSpeed > 0`.
- El `InputMap` debe tener `forward`, `back`, `left` y `right`; si falta una, el
  arranque falla con un mensaje que la nombra.
- Si la simulación está en pausa, el controlador mira pero no se desplaza.
- El movimiento del controlador no resuelve colisión; para un jugador usa
  `CollisionWorld`.

### El ratón no gira en primera persona

- El cursor debe estar capturado si esperas el comportamiento de FPS:
  `input.setCursorCaptured(true)`.
- Comprueba que el controlador esté habilitado y que no haya otro controlador
  escribiendo en la cámara después.

### La interpolación no se nota

- `InterpolationSystem` es opt-in: hay que instalarlo.
- Solo interpola entidades con `Transform`; `MatrixTransform` no se interpola.
- Los sistemas que mueven entidades deben tener prioridad mayor que `-1000`.
- Si no hay pasos fijos entre frames, `alpha` no avanza y no hay nada que
  interpolar.

## Sprites

### Un sprite no se ve

- Necesita un componente espacial (`Transform` o `MatrixTransform`).
- Comprueba que `Renderer3D` esté instalado y que la entidad no esté detrás de
  una malla opaca.
- El tamaño debe ser mayor que cero y la textura no puede ser nula.
- Si está en una capa muy baja, otro sprite puede taparlo.

### El sprite se ve como un cuadrado de color

- La textura no tiene canal alfa o es opaca.
- El `tint` está a cero.
- La textura no se cargó y se está usando una textura blanca.

### La animación no cambia de fotograma

- Falta instalar `SpriteAnimationSystem`.
- La lista de fotogramas tiene un solo elemento.
- La animación es de un solo tiro y ya terminó.
- Los FPS son demasiado altos para el paso fijo configurado.

### El sprite cilíndrico se inclina

`CYLINDRICAL` solo mantiene el eje Y del mundo. Si necesitas una orientación
completamente fija, usa `FIXED` y controla la rotación desde el `Transform`.

## UI

### La UI no aparece

- Falta instalar `UiModule`; sin él no hay servicio `Ui` y el renderer no llama
  al pase de UI.
- El módulo que añade órdenes corre antes de `UiModule` (970) o después de
  `Renderer3D` (1000). Usa una prioridad entre 971 y 999.
- El color tiene alfa cero o la orden está fuera de la ventana.
- La capa es `BACKGROUND` y otro panel opaco la tapa.

### `No hay servicio registrado para mandarina.render.Ui`

`UiModule` no está instalado o arranca después del consumidor. `UiModule` tiene
prioridad 970; el consumidor debe tener una prioridad mayor.

### El texto se ve pixelado o en mayúsculas

La fuente es bitmap 5x7 y convierte el texto a mayúsculas. Para texto más grande,
sube `scale`; para tipografía real haría falta otra fuente, que no está
implementada.

### La imagen no se ve

- El `tint` tiene alfa cero.
- La textura es totalmente transparente.
- La imagen está fuera de la ventana o detrás de otro elemento de la misma capa.
- `TextureData` no puede ser nulo: la orden lo rechaza al construirse.

### La UI se descuadra al redimensionar

Se están usando coordenadas absolutas en lugar de anclas. Usa `Anchor` y offsets
relativos a los bordes; el renderer recalcula la posición con el tamaño actual de
la ventana en cada frame.

### `La escala debe ser finita y mayor que cero`

`Ui.text` valida la escala. Usa un valor positivo, por ejemplo `1.5f` o `2f`.

### La UI no reacciona al ratón

- Falta `UiModule`; sin él no se construye el `UiInput` y los widgets no reciben
  hover ni clics.
- El cursor está capturado: la UI ignora el ratón. Libera con
  `input.setCursorCaptured(false)` al abrir el menú.
- El `UiId` cambia entre frames o no es único.
- El rectángulo del widget no contiene el cursor.
- El widget está deshabilitado.

### El botón no se activa

El clic se dispara al **soltar** dentro del rectángulo. Si el botón se pulsó y se
soltó fuera, no hay clic. Comprueba que el rectángulo no cambie entre la pulsación
y la liberación.

### `Tab` no mueve el foco

- No hay widgets interactivos declarados en el frame anterior.
- El widget está deshabilitado y no entra en el orden de foco.
- `ui.clearFocus()` se llama cada frame.
- El foco se calcula con el orden del frame anterior; en el primer frame tras
  abrir un menú, usa `ui.focus(id)`.

### El menú no bloquea el juego

`ui.modal(true)` solo afecta a los flags del frame. Los sistemas de juego corren
antes que la UI, así que leen el estado anterior. Para menús, pausa la simulación.
Para un HUD clicable, comparte un estado de menú o consulta `wantsMouse()` al
principio del frame siguiente.

### `El nodo de layout ... todavía no tiene rect`

- Falta instalar `UiLayoutModule` (prioridad 965).
- El árbol se construye después de 965; constrúyelo en una prioridad menor.
- No se llamó a `layout.compute(...)` en un test.
- El panel tiene un id distinto del que se consulta.

### `No hay ningún nodo de layout con id`

El id no se registró. Revisa que el slot se haya añadido con el mismo texto y
que `layout.clear()` no se haya llamado después de construirlo.

### `Id de layout duplicado`

Dos paneles, columnas, filas o slots usan el mismo id. Los ids son globales
dentro de un `UiLayout`; usa prefijos por pantalla: `menu.play`, `hud.title`.

### El layout se actualiza un frame tarde

El consumidor construye el árbol después de la prioridad 965. Muévelo a una
prioridad menor (por ejemplo 950) o construye el árbol una sola vez y solo
cámbialo cuando cambie la pantalla.

## Diagnóstico rápido

```bash
./gradlew :demo:run --args='--list'
./gradlew :demo:run --args='--headless --frames 120 --hz 60'
./gradlew test --tests 'mandarina.core.EngineLoopTest'
```

Si el problema es de orden o tiempo, reproduce con `tick(dt)` en un test: es la
forma más rápida de ver la secuencia exacta de llamadas.
