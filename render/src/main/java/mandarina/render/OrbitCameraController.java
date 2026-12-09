package mandarina.render;

import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;
import mandarina.input.Input;
import mandarina.input.MouseButton;
import mandarina.math.Vec3;

import java.util.Objects;

/**
 * Controlador orbital: arrastra con un botón del ratón para girar y usa la
 * rueda para acercar o alejar.
 *
 * <p>Mantiene el estado de órbita (objetivo, distancia, yaw y pitch) y cada
 * frame lo escribe en la {@link Camera} genérica. La cámara no guarda estado de
 * órbita; este controlador es una pieza intercambiable.
 *
 * <p>Es un módulo libre en prioridad 900, anterior a los controles (950) y al
 * render (1000), para que el frame se dibuje con la cámara ya actualizada.
 */
@EngineModule(id = "camera", priority = 900, autoInstall = false)
public final class OrbitCameraController implements FreeStep {

    private static final float MIN_PITCH = (float) Math.toRadians(-83);
    private static final float MAX_PITCH = (float) Math.toRadians(83);
    private static final float DEFAULT_YAW = 0.65f;
    private static final float DEFAULT_PITCH = 0.42f;
    private static final float DEFAULT_DISTANCE = 14f;
    private static final float DEFAULT_MIN_DISTANCE = 2.5f;
    private static final float DEFAULT_MAX_DISTANCE = 80f;
    private static final float DEFAULT_SENSITIVITY = 0.005f;

    private final MouseButton orbitButton;
    private final float sensitivity;

    private Vec3 target = Vec3.ZERO;
    private float yaw = DEFAULT_YAW;
    private float pitch = DEFAULT_PITCH;
    private float distance = DEFAULT_DISTANCE;
    private float minDistance = DEFAULT_MIN_DISTANCE;
    private float maxDistance = DEFAULT_MAX_DISTANCE;
    private boolean enabled = true;

    private Camera camera;
    private Input input;

    /** Controlador por defecto: botón izquierdo y sensibilidad estándar. */
    public OrbitCameraController() {
        this(MouseButton.LEFT, DEFAULT_SENSITIVITY);
    }

    /**
     * @param orbitButton botón que gira la cámara mientras se mantiene pulsado
     * @param sensitivity radianes por píxel de movimiento del cursor
     */
    public OrbitCameraController(MouseButton orbitButton, float sensitivity) {
        this.orbitButton = Objects.requireNonNull(orbitButton, "orbitButton");
        if (!(sensitivity > 0) || !Float.isFinite(sensitivity)) {
            throw new IllegalArgumentException("La sensibilidad debe ser finita y mayor que cero: " + sensitivity);
        }
        this.sensitivity = sensitivity;
    }

    @Override
    public void onStart(EngineServices services) {
        camera = services.require(Camera.class, "camera");
        input = services.require(Input.class, "camera");
        if (enabled) {
            apply();
        }
    }

    @Override
    public void onFrame(FrameContext frame) {
        if (!enabled) {
            return;
        }
        if (input.isMouseDown(orbitButton)) {
            orbit(
                    -input.mouseDeltaX() * sensitivity,
                    input.mouseDeltaY() * sensitivity
            );
        }
        float scroll = input.scrollDelta();
        if (scroll != 0) {
            zoom(scroll);
        }
        apply();
    }

    /** @return {@code true} si el controlador actualiza la cámara */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Habilita o deshabilita el controlador sin quitarlo del motor.
     *
     * @param enabled {@code true} para que vuelva a escribir en la cámara
     * @return este controlador, para encadenar
     */
    public OrbitCameraController setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (enabled) {
            applyIfStarted();
        }
        return this;
    }

    /**
     * @param target nuevo punto de órbita
     * @return este controlador, para encadenar
     */
    public OrbitCameraController setTarget(Vec3 target) {
        this.target = requirePoint(target, "target");
        applyIfStarted();
        return this;
    }

    /**
     * @param distance distancia al objetivo
     * @return este controlador, para encadenar
     */
    public OrbitCameraController setDistance(float distance) {
        this.distance = clamp(distance, minDistance, maxDistance);
        applyIfStarted();
        return this;
    }

    /**
     * @param yaw   giro horizontal en radianes
     * @param pitch inclinación en radianes
     * @return este controlador, para encadenar
     */
    public OrbitCameraController setAngles(float yaw, float pitch) {
        this.yaw = yaw;
        this.pitch = clamp(pitch, MIN_PITCH, MAX_PITCH);
        applyIfStarted();
        return this;
    }

    /**
     * @param min distancia mínima
     * @param max distancia máxima
     * @return este controlador, para encadenar
     */
    public OrbitCameraController setDistanceLimits(float min, float max) {
        if (!(min > 0) || !(max > min)) {
            throw new IllegalArgumentException("Los límites deben cumplir 0 < min < max: " + min + ", " + max);
        }
        this.minDistance = min;
        this.maxDistance = max;
        this.distance = clamp(distance, minDistance, maxDistance);
        applyIfStarted();
        return this;
    }

    /** @return posición calculada de la cámara */
    public Vec3 position() {
        float cosPitch = (float) Math.cos(pitch);
        return target.add(new Vec3(
                distance * cosPitch * (float) Math.sin(yaw),
                distance * (float) Math.sin(pitch),
                distance * cosPitch * (float) Math.cos(yaw)
        ));
    }

    /** @return punto de órbita */
    public Vec3 target() {
        return target;
    }

    /** @return distancia actual al objetivo */
    public float distance() {
        return distance;
    }

    /** @return giro horizontal en radianes */
    public float yaw() {
        return yaw;
    }

    /** @return inclinación en radianes */
    public float pitch() {
        return pitch;
    }

    /**
     * Gira la cámara; los deltas están en radianes.
     *
     * @param deltaYaw   variación horizontal
     * @param deltaPitch variación vertical
     */
    public void orbit(float deltaYaw, float deltaPitch) {
        yaw += deltaYaw;
        pitch = clamp(pitch + deltaPitch, MIN_PITCH, MAX_PITCH);
    }

    /**
     * Acerca o aleja con la rueda.
     *
     * @param amount pasos de rueda; normalmente ±1 por muesca
     */
    public void zoom(float amount) {
        distance = clamp(distance * (float) Math.pow(0.88, amount), minDistance, maxDistance);
    }

    private void applyIfStarted() {
        if (camera != null && enabled) {
            apply();
        }
    }

    private void apply() {
        camera.lookAt(position(), target);
    }

    private static Vec3 requirePoint(Vec3 value, String name) {
        if (value == null) {
            throw new IllegalArgumentException(name + " no puede ser nulo");
        }
        return value;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
