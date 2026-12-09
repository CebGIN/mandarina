package mandarina.render;

import mandarina.core.ConfigurationException;
import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;
import mandarina.input.Input;
import mandarina.math.Vec3;

import java.util.List;

/**
 * Cámara en primera persona controlada por ratón.
 *
 * <p>Mantiene posición, yaw y pitch, y escribe en la {@link Camera} genérica.
 * El ratón gira la vista; opcionalmente, con {@link #setMoveSpeed(float)}, se
 * puede desplazar con las acciones {@code forward}, {@code back}, {@code left}
 * y {@code right} para una cámara de espectador. Con velocidad cero solo mira,
 * que es lo que necesita un juego que mueve al jugador con colisión.
 *
 * <p>Es un módulo libre en prioridad 901: va después de
 * {@link OrbitCameraController} (900) y antes de los controles (950) y el
 * render (1000). Si se instala junto al controlador orbital, solo uno debe estar
 * habilitado; usa {@link #setEnabled(boolean)} para alternarlos.
 */
@EngineModule(id = "camera-fps", priority = 901, autoInstall = false)
public final class FirstPersonCameraController implements FreeStep {

    private static final float MIN_PITCH = (float) Math.toRadians(-89);
    private static final float MAX_PITCH = (float) Math.toRadians(89);
    private static final float DEFAULT_SENSITIVITY = 0.0025f;
    private static final List<String> MOVE_ACTIONS = List.of("back", "forward", "left", "right");

    private float sensitivity = DEFAULT_SENSITIVITY;
    private float moveSpeed;
    private Vec3 position = Vec3.ZERO;
    private float yaw;
    private float pitch;
    private boolean enabled = true;

    private Camera camera;
    private Input input;

    /** Controlador por defecto: mira con el ratón y no se mueve solo. */
    public FirstPersonCameraController() {
    }

    /**
     * @param sensitivity radianes por píxel de movimiento del cursor
     */
    public FirstPersonCameraController(float sensitivity) {
        setSensitivity(sensitivity);
    }

    @Override
    public void onStart(EngineServices services) {
        camera = services.require(Camera.class, "camera-fps");
        input = services.require(Input.class, "camera-fps");
        if (moveSpeed > 0) {
            requireMovementActions();
        }
        syncFromCamera();
        if (enabled) {
            apply();
        }
    }

    @Override
    public void onFrame(FrameContext frame) {
        if (!enabled) {
            return;
        }
        yaw += input.mouseDeltaX() * sensitivity;
        pitch = clamp(pitch - input.mouseDeltaY() * sensitivity, MIN_PITCH, MAX_PITCH);
        move(frame);
        apply();
    }

    /** @return sensibilidad en radianes por píxel */
    public float sensitivity() {
        return sensitivity;
    }

    /**
     * @param sensitivity radianes por píxel
     * @return este controlador, para encadenar
     */
    public FirstPersonCameraController setSensitivity(float sensitivity) {
        if (!(sensitivity > 0) || !Float.isFinite(sensitivity)) {
            throw new IllegalArgumentException("La sensibilidad debe ser finita y mayor que cero: " + sensitivity);
        }
        this.sensitivity = sensitivity;
        return this;
    }

    /** @return velocidad de desplazamiento en unidades por segundo; 0 = quieto */
    public float moveSpeed() {
        return moveSpeed;
    }

    /**
     * Activa el desplazamiento libre. Requiere las acciones {@code forward},
     * {@code back}, {@code left} y {@code right} en el {@code InputMap}.
     *
     * @param moveSpeed unidades por segundo; cero desactiva el movimiento
     * @return este controlador, para encadenar
     */
    public FirstPersonCameraController setMoveSpeed(float moveSpeed) {
        if (!(moveSpeed >= 0) || !Float.isFinite(moveSpeed)) {
            throw new IllegalArgumentException("La velocidad debe ser finita y no negativa: " + moveSpeed);
        }
        this.moveSpeed = moveSpeed;
        if (moveSpeed > 0 && input != null) {
            requireMovementActions();
        }
        return this;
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
    public FirstPersonCameraController setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (enabled) {
            applyIfStarted();
        }
        return this;
    }

    /** @return posición actual de la cámara */
    public Vec3 position() {
        return position;
    }

    /**
     * @param position nueva posición
     * @return este controlador, para encadenar
     */
    public FirstPersonCameraController setPosition(Vec3 position) {
        if (position == null) {
            throw new IllegalArgumentException("position no puede ser nulo");
        }
        this.position = position;
        applyIfStarted();
        return this;
    }

    /** @return giro horizontal en radianes */
    public float yaw() {
        return yaw;
    }

    /** @return inclinación en radianes, limitada a ±89° */
    public float pitch() {
        return pitch;
    }

    /**
     * @param yaw   giro horizontal en radianes
     * @param pitch inclinación en radianes
     * @return este controlador, para encadenar
     */
    public FirstPersonCameraController setAngles(float yaw, float pitch) {
        this.yaw = yaw;
        this.pitch = clamp(pitch, MIN_PITCH, MAX_PITCH);
        applyIfStarted();
        return this;
    }

    /**
     * Copia posición y orientación desde la cámara actual. Sirve para entrar en
     * primera persona sin dar un salto cuando otro controlador movía la cámara.
     */
    public void syncFromCamera() {
        if (camera == null) {
            throw new IllegalStateException("syncFromCamera requiere que el motor haya arrancado");
        }
        position = camera.position();
        Vec3 direction = camera.target().sub(position);
        if (direction.lengthSquared() == 0) {
            yaw = 0;
            pitch = 0;
            return;
        }
        direction = direction.normalize();
        pitch = clamp((float) Math.asin(clamp(direction.y(), -1, 1)), MIN_PITCH, MAX_PITCH);
        yaw = (float) Math.atan2(direction.x(), -direction.z());
    }

    /**
     * Desplaza la cámara. No resuelve colisión: el consumidor decide si usa
     * este atajo de espectador o mueve al jugador con {@code CollisionWorld}.
     *
     * @param delta desplazamiento en unidades de mundo
     */
    public void move(Vec3 delta) {
        if (delta == null) {
            throw new IllegalArgumentException("delta no puede ser nulo");
        }
        position = position.add(delta);
        applyIfStarted();
    }

    /** @return dirección de vista completa, normalizada */
    public Vec3 forward() {
        float cosPitch = (float) Math.cos(pitch);
        return new Vec3(
                (float) Math.sin(yaw) * cosPitch,
                (float) Math.sin(pitch),
                -(float) Math.cos(yaw) * cosPitch
        );
    }

    /** @return vector derecha horizontal, útil para desplazarse sin volar */
    public Vec3 right() {
        return new Vec3((float) Math.cos(yaw), 0, (float) Math.sin(yaw));
    }

    private void move(FrameContext frame) {
        if (moveSpeed <= 0 || frame.paused()) {
            return;
        }
        float forwardAmount = input.axis("back", "forward");
        float rightAmount = input.axis("left", "right");
        if (forwardAmount == 0 && rightAmount == 0) {
            return;
        }
        Vec3 direction = forwardFlat().scale(forwardAmount)
                .add(right().scale(rightAmount));
        if (direction.lengthSquared() > 1) {
            direction = direction.normalize();
        }
        position = position.add(direction.scale(moveSpeed * (float) frame.frameDeltaSeconds()));
    }

    private Vec3 forwardFlat() {
        return new Vec3((float) Math.sin(yaw), 0, -(float) Math.cos(yaw));
    }

    private void apply() {
        camera.lookAt(position, position.add(forward()));
    }

    private void applyIfStarted() {
        if (camera != null && enabled) {
            apply();
        }
    }

    private void requireMovementActions() {
        for (String action : MOVE_ACTIONS) {
            if (!input.map().has(action)) {
                throw new ConfigurationException("FirstPersonCameraController con movimiento necesita la acción '"
                        + action + "'. Acciones disponibles: " + input.map().actions());
            }
        }
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
