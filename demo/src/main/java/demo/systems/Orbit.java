package demo.systems;

/**
 * Componente de demo: un cubo que orbita alrededor del origen.
 *
 * @param radius distancia al centro
 * @param speed  velocidad angular en radianes por segundo
 * @param phase  fase inicial en radianes
 * @param height altura base en Y
 */
public record Orbit(float radius, float speed, float phase, float height) {
}
