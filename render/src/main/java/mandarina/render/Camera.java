package mandarina.render;

import mandarina.math.Mat4;
import mandarina.math.Vec3;

/**
 * Cámara orbital alrededor de un objetivo.
 *
 * <p>Los controles son deliberadamente mínimos: arrastrar con el botón
 * izquierdo gira, la rueda acerca o aleja. La proyección se recalcula con el
 * aspecto de la ventana en cada frame.
 */
public final class Camera {

    private static final float MIN_PITCH = (float) Math.toRadians(-83);
    private static final float MAX_PITCH = (float) Math.toRadians(83);

    private Vec3 target = Vec3.ZERO;
    private float yaw = 0.65f;
    private float pitch = 0.42f;
    private float distance = 14f;
    private float fovY = (float) Math.toRadians(60);
    private final float near = 0.1f;
    private final float far = 300f;

    public Vec3 position() {
        float cosPitch = (float) Math.cos(pitch);
        return target.add(new Vec3(
                distance * cosPitch * (float) Math.sin(yaw),
                distance * (float) Math.sin(pitch),
                distance * cosPitch * (float) Math.cos(yaw)
        ));
    }

    public Mat4 view() {
        return Mat4.lookAt(position(), target, Vec3.UP);
    }

    public Mat4 projection(float aspect) {
        return Mat4.perspective(fovY, aspect, near, far);
    }

    /** Gira la cámara; los deltas están en radianes. */
    public void orbit(float deltaYaw, float deltaPitch) {
        yaw += deltaYaw;
        pitch = clamp(pitch + deltaPitch, MIN_PITCH, MAX_PITCH);
    }

    /** Acerca o aleja con la rueda; {@code amount} suele ser ±1 por muesca. */
    public void zoom(float amount) {
        distance = clamp(distance * (float) Math.pow(0.88, amount), 2.5f, 80f);
    }

    public void setTarget(Vec3 target) {
        this.target = target;
    }

    public void setDistance(float distance) {
        this.distance = clamp(distance, 2.5f, 80f);
    }

    public float distance() {
        return distance;
    }

    public Vec3 target() {
        return target;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
