package mandarina.render;

import mandarina.math.Mat4;
import mandarina.math.Vec3;

/**
 * Cálculo de la matriz de un sprite según su modo de billboard.
 *
 * <p>No toca OpenGL; se puede probar con matrices y una {@link Camera}.
 */
final class SpriteGeometry {

    private static final float EPSILON = 1e-8f;

    private SpriteGeometry() {
    }

    /**
     * @param sprite  sprite que se va a dibujar
     * @param spatial transformación de la entidad
     * @param camera  cámara actual
     * @return la matriz que lleva el quad unitario al mundo
     */
    static Mat4 matrixFor(Sprite sprite, Mat4 spatial, Camera camera) {
        Vec3 position = spatial.transformPoint(Vec3.ZERO);
        float width = sprite.width();
        float height = sprite.height();

        return switch (sprite.mode()) {
            case FIXED -> spatial.multiply(Mat4.scale(new Vec3(width, height, 1)));
            case FACING_CAMERA -> facingCamera(position, width, height, camera);
            case CYLINDRICAL -> cylindrical(position, width, height, camera);
        };
    }

    private static Mat4 facingCamera(Vec3 position, float width, float height, Camera camera) {
        Vec3 forward = camera.forward();
        Vec3 right = camera.right();
        Vec3 up = right.cross(forward).normalize();
        Vec3 towardsCamera = forward.negate();
        return Mat4.basis(right.scale(width), up.scale(height), towardsCamera, position);
    }

    private static Mat4 cylindrical(Vec3 position, float width, float height, Camera camera) {
        Vec3 forward = camera.forward();
        Vec3 flat = new Vec3(forward.x(), 0, forward.z());
        if (flat.lengthSquared() < EPSILON) {
            return facingCamera(position, width, height, camera);
        }
        Vec3 flatForward = flat.normalize();
        Vec3 right = flatForward.cross(Vec3.UP).normalize();
        Vec3 towardsCamera = flatForward.negate();
        return Mat4.basis(right.scale(width), Vec3.UP.scale(height), towardsCamera, position);
    }
}
