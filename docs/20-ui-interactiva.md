# UI interactiva y layout automático

La [UI de pantalla](19-ui.md) dibuja texto, rectángulos e imágenes. Esta capa
añade lo necesario para HUD y menús de verdad: identidad estable por widget,
ratón, foco de teclado y un árbol de layout que se recalcula dentro del bucle.

La UI sigue siendo **inmediata**: cada frame se reconstruyen las órdenes. Lo que
se conserva entre frames es el estado de interacción (foco, hover, arrastre) y,
si el consumidor lo desea, el árbol de layout.

## 1. Orden en el frame

| Prioridad | Pieza | Responsabilidad |
|---|---|---|
| 950 | módulo del consumidor | Actualizar el árbol de `UiLayout` |
| 965 | `UiLayoutModule` | Calcular `x`, `y`, `width`, `height` de cada nodo |
| 970 | `UiModule` | Publicar `Ui` y capturar la entrada del frame |
| 990 | HUD/menú del consumidor | Dibujar e interactuar con `layout.rect(id)` |
| 1000 | `Renderer3D` | Dibujar mallas, sprites y UI |

El layout se calcula **antes** de que la UI dibuje, así que los rectángulos de
este frame están listos. Si el consumidor actualiza el árbol después de 965, el
cambio se aplica al frame siguiente; para menús estables no se nota.

## 2. Instalación

```java
UiLayout layout = new UiLayout();
engine.services().register(UiLayout.class, layout); // el consumidor es el dueño

engine.install(new DemoLayout());     // prioridad 950: construye el árbol
engine.install(new UiLayoutModule()); // prioridad 965: calcula
engine.install(new UiModule());       // prioridad 970: input + Ui
engine.install(new DemoHud(icon));    // prioridad 990: dibuja e interactúa
engine.install(new Renderer3D());     // prioridad 1000
```

Registrar `UiLayout` a mano permite que un módulo anterior a 965 lo use en su
`onStart`. Si no se registra, `UiLayoutModule` crea uno y lo publica, pero el
consumidor tendrá que construir el árbol después de 965 o esperar un frame.

## 3. Árbol de layout

`UiLayout` solo guarda geometría. No dibuja ni interactúa.

```java
layout.clear();

layout.panel("menu", Anchor.CENTER, 460, 380, UiInsets.all(24))
        .column("menu.column", 12)
        .slot("menu.title", 40)
        .space(8)
        .slot("menu.continue", 48)
        .slot("menu.step", 48)
        .slot("menu.quit", 48)
        .space(4)
        .slot("menu.hint", 24);
```

- `panel(id, anchor, width, height, padding)` crea un panel raíz anclado a la
  ventana. Admite `offsetX`/`offsetY` para dejar márgenes.
- `column(id, gap)` apila hijos en vertical; `row(id, gap)` en horizontal.
- `slot(id, mainSize)` reserva un área con nombre. En una columna, el tamaño es
  la altura; en una fila, el ancho. El eje transversal se estira por defecto.
- `space(amount)` añade separación sin id.
- `padding`, `gap` y `align` ajustan el interior.

Tamaños:

| `UiSize` | Significado |
|---|---|
| `UiSize.fixed(px)` | Píxeles exactos |
| `UiSize.percent(f)` | Fracción del espacio disponible, en `[0, 1]` |
| `UiSize.fill()` | Reparte el espacio restante |

En una columna, los hijos `fill` se reparten la altura que queda después de los
fijos y porcentajes. En una fila ocurre lo mismo con el ancho. `UiAlign` decide
la alineación en el eje transversal (`START`, `CENTER`, `END`, `STRETCH`).

Después de calcular se consulta:

```java
UiRect play = layout.rect("menu.continue");
```

El árbol es retenido. Para una pantalla dinámica, llama a `layout.clear()` y
vuelve a construirlo antes de la prioridad 965. Para un menú estable, constrúyelo
una sola vez.

Se pueden tener varios paneles raíz independientes: HUD abajo a la izquierda,
imagen arriba a la derecha, menú centrado.

## 4. Interacción

Cada widget necesita un `UiId` estable:

```java
private static final UiId PLAY = UiId.of("menu.play");
```

`UiModule` construye un `UiInput` por frame con posición del cursor, botones,
flechas, Tab, Shift, Enter y Espacio. Después, `Ui` ofrece:

```java
UiInteraction hit = ui.interact(id, rect);

boolean hovered = hit.hovered();
boolean pressed = hit.pressed();
boolean held    = hit.held();
boolean clicked = hit.clicked();
boolean focused = hit.focused();
```

- El hover se calcula con el cursor. Si el cursor está capturado, se ignora.
- El clic se dispara al **soltar** el botón dentro del rectángulo.
- Un widget deshabilitado no recibe entrada ni entra en el orden de foco.
- `interact` sirve para construir widgets propios; no dibuja nada.

### Widgets incluidos

```java
if (ui.button(PLAY, rect, "JUGAR")) {
    empezar();
}

boolean sonido = ui.toggle(SOUND, toggleRect, "SONIDO", sonidoActual);
float volumen = ui.slider(VOLUME, sliderRect, volumenActual, 0, 1);
ui.progressBar(barRect, vida, 0, 100);
```

`button`, `toggle`, `slider` y `progressBar` usan `UiStyle`. El estilo por
defecto es oscuro con acento ámbar:

```java
UiStyle style = UiStyle.defaults();
ui.button(PLAY, rect, "JUGAR", style, true);
```

Los colores son `Vec4` en `[0, 1]`. El estilo incluye fondo normal, hover,
pulsado, borde, borde con foco, texto y texto deshabilitado.

## 5. Foco y teclado

- `Tab` avanza el foco; `Shift+Tab` retrocede.
- `Enter` o `Espacio` activan el widget enfocado.
- Al pulsar con el ratón, el widget recibe el foco.
- `ui.focus(id)` enfoca uno concreto; `ui.clearFocus()` lo quita.
- `ui.focusedId()` devuelve el foco actual.
- Un slider enfocado se ajusta con las flechas izquierda/derecha o arriba/abajo.

El orden de foco es el orden de declaración de los widgets en el frame. Si un
widget deja de dibujarse, desaparece del orden y el foco se puede limpiar con
`clearFocus()` al cerrar la pantalla.

## 6. Entrada modal y gating

`Ui` expone:

```java
ui.modal(true);      // menú abierto: captura ratón y teclado
ui.wantsMouse();     // el juego debería ignorar el ratón
ui.wantsKeyboard();  // el juego debería ignorar el teclado
```

- `modal(true)` hay que llamarlo en cada frame mientras el menú esté abierto.
  Se reinicia a `false` al empezar el siguiente frame.
- `wantsMouse()` también es `true` cuando el cursor está sobre un widget o se
  está arrastrando.
- `wantsKeyboard()` es `true` con un menú modal, al mover el foco con Tab o al
  activar un widget con teclado.

Como los sistemas de juego corren antes que la UI, normalmente leen estos flags
del frame anterior. Para menús, lo más simple es **pausar la simulación**; así no
hay doble consumo de entrada. Para un HUD clicable sin pausa, comparte un estado
de menú o consulta los flags al principio del frame siguiente.

Al abrir un menú, libera el cursor:

```java
input.setCursorCaptured(false);
```

Al cerrarlo, vuelve a capturarlo si el juego usa primera persona.

## 7. Ratón y HiDPI

`Window` convierte la posición del cursor a coordenadas de framebuffer con la
escala de la ventana. `Input.mouseX()` / `mouseY()` y `Ui` trabajan en esas
coordenadas, las mismas que usa la UI para dibujar. En una pantalla HiDPI no hay
que multiplicar a mano.

`InputSource` añade:

```java
float mouseX();
float mouseY();
boolean wasMouseReleased(MouseButton button);
```

## 8. Demo

La demo instala `UiLayoutModule` y un menú de pausa real:

- panel HUD construido con layout (título, tres líneas de métricas);
- imagen en un panel anclado arriba a la derecha;
- menú centrado con `CONTINUAR`, `PASO` y `SALIR`;
- hover, pulsado y foco visibles;
- navegación con ratón o `Tab` / `Enter`;
- `Espacio` sigue pausando y reanudando desde `DemoControls`.

`DemoLayout` construye el árbol en la prioridad 950; `DemoHud` solo consulta
`layout.rect(...)` y dibuja.

## 9. Tests

La interacción y el layout se prueban sin OpenGL:

- `UiInteractionTest`: hover, pulsación, clic al soltar, release fuera, cursor
  capturado, foco con Tab/Shift+Tab, Enter, modal, widgets deshabilitados,
  sliders y toggles.
- `UiLayoutTest`: anclas, padding, columnas, filas, `fill`, porcentajes,
  alineación, anidamiento, múltiples raíces e ids duplicados.
- `UiRectTest`: bordes, `contains`, `inset`, traslación y validaciones.
- `InputTest`: posición del ratón y liberación de botón.

## 10. Límites actuales

- Sin campos de texto ni entrada de caracteres (`glfwSetCharCallback`).
- Sin recorte con `glScissor` ni listas con scroll.
- Sin navegación con gamepad.
- El árbol de layout no guarda widgets: solo geometría. El dibujo y la
  interacción siguen siendo inmediatos.
- El layout cubre un subconjunto de flexbox: panel, columna, fila, `fixed`,
  `percent`, `fill`, `padding`, `gap` y alineación. No hay grid ni wrap.
- Evita solapar widgets interactivos en la misma capa; el hover se resuelve en
  orden de declaración. Para pantallas superpuestas usa capas y `modal`.
- Sin texto multilínea ni fuente configurable; la fuente sigue siendo 5x7.

Para menús con muchas filas o ajustes, el siguiente paso sería un campo de texto
y recorte con scroll. Para ventanas arrastrables, un árbol de widgets retenido.
