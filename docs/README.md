# Manual de Mandarina

Este directorio es el manual de referencia del motor. Está escrito para
consultarse, no para leerse de corrido: cada capítulo cubre una pieza y enlaza
con las demás.

## Índice

1. [Primer proyecto](01-primer-proyecto.md) — arrancar, compilar y crear un módulo.
2. [Arquitectura](02-arquitectura.md) — qué hay en cada módulo de Gradle y por qué.
3. [El bucle](03-el-bucle.md) — tiempo, orden, concurrencia, pausa y métricas.
4. [Módulos y sistemas](04-modulos-y-sistemas.md) — contrato, ciclo de vida y registro.
5. [ECS](05-ecs.md) — entidades, componentes, consultas y sistemas.
6. [Servicios](06-servicios.md) — dependencias tipadas entre piezas.
7. [Configuración y CLI](07-configuracion-y-cli.md) — `EngineConfig` y flags.
8. [Render](08-render.md) — ventana, OpenGL, cámara, cubos, sprites y UI.
9. [Matemática](09-matematica.md) — vectores, matrices y transformaciones.
10. [Pruebas](10-pruebas.md) — cómo se verifica el motor y cómo escribir tests.
11. [Problemas frecuentes](11-problemas-frecuentes.md) — errores típicos y su causa.
12. [Referencia de API](12-referencia-api.md) — firmas y contratos.
13. [Decisiones de diseño](13-decisiones-de-diseno.md) — por qué el motor es así.
14. [Carga de mallas y texturas](14-carga-de-mallas-y-texturas.md) — OBJ, PNG, CPU/GPU y caché.
15. [Colisión](15-colision.md) — AABB locales, OBB, raycast y movimiento.
16. [Entrada y cámara](16-entrada-y-camara.md) — acciones, ratón, captura y cámara.
17. [Publicación](17-publicacion.md) — Maven local y composite build.
18. [Sprites y billboards](18-sprites.md) — quads, animación y orden de dibujo.
19. [UI de pantalla](19-ui.md) — HUD, capas, anclas, texto e imágenes.
20. [UI interactiva y layout automático](20-ui-interactiva.md) — widgets, foco, ratón y árbol de layout.

## Estado de esta versión

| Pieza | Estado |
|---|---|
| Bucle, prioridades, cadencias, paralelismo por tier | Implementado |
| Pausa, escala de tiempo, paso manual, métricas | Implementado |
| Altas y bajas en caliente | Implementado, sin recarga de clases |
| ECS con generaciones y consultas por tipo | Implementado |
| Registro generado por procesador de anotaciones | Implementado |
| Servicios tipados | Implementado |
| Render 3D mínimo (cubos, cámara, overlay) | Implementado |
| Entrada por acciones, ratón y captura de cursor | Implementado |
| Cámara genérica y controlador orbital | Implementado |
| Cámara en primera persona con mirada y desplazamiento | Implementado |
| Interpolación de render opt-in (`InterpolationSystem`) | Implementado |
| Carga de mallas OBJ y texturas PNG/JPEG | Implementado |
| Sprites, billboards y animación de texturas | Implementado |
| UI inmediata: texto, rectángulos, imágenes, capas y anclas | Implementado |
| Widgets, foco, ratón y layout automático por módulo | Implementado |
| Colisión AABB/OBB, raycast y `moveAndSlide` | Implementado |
| Publicación Maven y composite build | Implementado |
| Matemática propia (`Vec3`, `Vec4`, `Mat4`, `Transform`) | Implementado |
| Linux y Windows | Soportado; nativos declarados para ambos |
| Interpolación de render | Implementada como sistema opt-in |

## Convenciones del manual

- Los fragmentos de código son compilables contra este repositorio salvo que se
  indique lo contrario.
- `Módulo` es una pieza del motor o del bucle; `Sistema` es un módulo de lógica
  ECS que recibe un `World`. `World` es el estado del juego.
- Las rutas de código se escriben desde la raíz del repositorio.
- Los comandos usan `./gradlew`; en Windows, `gradlew.bat`.

## Mapa de dependencias

```mermaid
graph TD
    demo[demo] --> engine[engine]
    demo --> render[render]
    demo -. annotationProcessor .-> processor[processor]
    render --> engine
    processor --> engine
```

El flujo de dependencias va siempre hacia el núcleo. `engine` no conoce `render`
ni la demo, y `render` no conoce la demo. El procesador solo lee la anotación del
núcleo y genera código; no se ejecuta en runtime.
