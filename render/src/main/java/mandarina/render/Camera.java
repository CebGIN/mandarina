package mandarina.render;

import mandarina.math.Mat4;
import mandarina.math.Vec3;

/**
 * Cámara genérica en perspectiva definida por posición, objetivo, vector
 * "arriba" y campo de visión.
 *
 * <p>No sabe de órbitas ni de controles: solo construye las matrices de vista y
 * proyección. {@link OrbitCameraController} es un controlador concreto que
 * mueve esta cámara en órbita; una vista en primera persona puede escribir
 * directamente en {@link #lookAt(Vec3, Vec3)}.
 *
 * <p>La convención de espacio de vista es la habitual: X a la derecha, Y hacia
 * arriba y la cámara mirando hacia {@code -Z}.
 */
public final class Camera {

    private static final float DEFAULT_FOV_Y = (float) Math.toRadians(60);
    private static final float DEFAULT_NEAR = 0.1f;
    private static final float DEFAULT_FAR = 300f;
    private static final Vec3 DEFAULT_POSITION = new Vec3(0, 0, 5);

    private Vec3 position;
    private Vec3 target;
    private Vec3 up;
    private float fovY;
    private float near;
    private float far;

    /**
     * Cámara por defecto: en {@code (0, 0, 5)} mirando al origen, 60° de campo
     * de visión y planos de recorte 0.1–300.
     */
    public Camera() {
        this(DEFAULT_POSITION, Vec3.ZERO);
    }

    /**
     * @param position posición inicial
     * @param target   punto al que mira
     */
    public Camera(Vec3 position, Vec3 target) {
        this(position, target, Vec3.UP, DEFAULT_FOV_Y, DEFAULT_NEAR, DEFAULT_FAR);
    }

    /**
     * @param position posición inicial
     * @param target   punto al que mira
     * @param up       vector "arriba"; no puede ser paralelo a la dirección de vista
     * @param fovY     campo de visión vertical en radianes
     * @param near     distancia del plano cercano
     * @param far      distancia del plano lejano
     */
    public Camera(Vec3 position, Vec3 target, Vec3 up, float fovY, float near, float far) {
        this.position = requirePoint(position, "position");
        this.target = requirePoint(target, "target");
        this.up = requireDirection(up, "up");
        this.fovY = requireFov(fovY);
        this.near = requireNear(near);
        if (!(far > near)) {
            throw new IllegalArgumentException("far debe ser mayor que near: near=" + near + ", far=" + far);
        }
        this.far = far;
    }

    /** @return la posición actual */
    public Vec3 position() {
        return position;
    }

    /**
     * @param position nueva posición
     */
    public void setPosition(Vec3 position) {
        this.position = requirePoint(position, "position");
    }

    /** @return el punto al que mira */
    public Vec3 target() {
        return target;
    }

    /**
     * @param target nuevo objetivo
     */
    public void setTarget(Vec3 target) {
        this.target = requirePoint(target, "target");
    }

    /**
     * Coloca la cámara y la orienta hacia un punto.
     *
     * @param position nueva posición
     * @param target   nuevo objetivo
     */
    public void lookAt(Vec3 position, Vec3 target) {
        setPosition(position);
        setTarget(target);
    }

    /**
     * Mantiene la posición y cambia el objetivo.
     *
     * @param target nuevo objetivo
     */
    public void lookAt(Vec3 target) {
        setTarget(target);
    }

    /** @return el vector "arriba" */
    public Vec3 up() {
        return up;
    }

    /**
     * @param up nuevo vector "arriba"
     */
    public void setUp(Vec3 up) {
        this.up = requireDirection(up, "up");
    }

    /** @return campo de visión vertical en radianes */
    public float fovY() {
        return fovY;
    }

    /**
     * @param fovY campo de visión vertical en radianes, en {@code (0, PI)}
     */
    public void setFovY(float fovY) {
        this.fovY = requireFov(fovY);
    }

    /** @return distancia del plano cercano */
    public float near() {
        return near;
    }

    /**
     * @param near distancia del plano cercano, mayor que cero
     */
    public void setNear(float near) {
        float value = requireNear(near);
        if (!(value < far)) {
            throw new IllegalArgumentException("near debe ser menor que far: near=" + value + ", far=" + far);
        }
        this.near = value;
    }

    /** @return distancia del plano lejano */
    public float far() {
        return far;
    }

    /**
     * @param far distancia del plano lejano, mayor que {@link #near()}
     */
    public void setFar(float far) {
        if (!(far > near)) {
            throw new IllegalArgumentException("far debe ser mayor que near: near=" + near + ", far=" + far);
        }
        this.far = far;
    }

    /**
     * Matriz de vista lista para el shader.
     *
     * @return {@code lookAt(posición, objetivo, arriba)}
     */
    public Mat4 view() {
        if (position.sub(target).lengthSquared() == 0) {
            throw new IllegalStateException("La cámara no puede mirar a su propia posición: " + position);
        }
        return Mat4.lookAt(position, target, up);
    }

    /**
     * @param aspect relación ancho/alto de la ventana
     * @return la matriz de proyección en perspectiva
     */
    public Mat4 projection(float aspect) {
        if (!(aspect > 0) || !Float.isFinite(aspect)) {
            throw new IllegalArgumentException("El aspecto debe ser finito y mayor que cero: " + aspect);
        }
        return Mat4.perspective(fovY, aspect, near, far);
    }

    /**
     * Dirección de vista normalizada.
     *
     * @return el vector unitario de la posición al objetivo, o cero si coinciden
     */
    public Vec3 forward() {
        return target.sub(position).normalize();
    }

    /**
     * Vector derecha normalizado, útil para movimiento lateral.
     *
     * @return {@code forward × up} normalizado
     */
    public Vec3 right() {
        return forward().cross(up).normalize();
    }

    private static Vec3 requirePoint(Vec3 value, String name) {
        if (value == null) {
            throw new IllegalArgumentException(name + " no puede ser nulo");
        }
        return value;
    }

    private static Vec3 requireDirection(Vec3 value, String name) {
        if (value == null || value.lengthSquared() == 0) {
            throw new IllegalArgumentException(name + " debe ser un vector no nulo");
        }
        return value;
    }

    private static float requireFov(float value) {
        if (!(value > 0) || !(value < (float) Math.PI)) {
            throw new IllegalArgumentException("fovY debe estar en (0, PI) radianes: " + value);
        }
        return value;
    }

    private static float requireNear(float value) {
        if (!(value > 0) || !Float.isFinite(value)) {
            throw new IllegalArgumentException("near debe ser finito y mayor que cero: " + value);
        }
        return value;
    }
}
