package mandarina.render;

/**
 * Capas de UI en orden de dibujo. El orden del enum es el orden de pintado:
 * {@code BACKGROUND} se dibuja antes que {@code OVERLAY}.
 */
public enum UiLayer {

    /** Fondos y paneles de pantalla completa. */
    BACKGROUND,

    /** Capa por defecto para elementos generales. */
    DEFAULT,

    /** HUD de juego: barras, instrucciones, cruz. */
    HUD,

    /** Menús y avisos que deben quedar por encima del HUD. */
    MENU,

    /** Capa superior para depuración o mensajes importantes. */
    OVERLAY
}
