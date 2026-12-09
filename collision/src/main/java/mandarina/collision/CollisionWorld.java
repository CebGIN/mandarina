package mandarina.collision;

import mandarina.core.EngineLog;
import mandarina.ecs.Entity;
import mandarina.ecs.World;
import mandarina.ecs.WorldMatrices;
import mandarina.math.Mat4;
import mandarina.math.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Mundo de colisión estático con consultas y movimiento de un cuerpo.
 *
 * <p>Los colliders son cajas locales transformadas por una matriz; en el mundo
 * son {@link OrientedBox}. El broadphase usa el AABB mundial y el narrowphase
 * SAT. El movimiento resuelve traslación, deslizamiento, suelo y escalones,
 * pero no aplica gravedad ni input: eso es responsabilidad del consumidor.
 *
 * <p>No es seguro entre hilos. Se usa desde el hilo de simulación.
 */
public final class CollisionWorld {

    private static final float EPSILON = 1e-4f;
    private static final float GROUND_PROBE = 0.02f;

    private final World world;
    private final List<StaticCollider> colliders = new ArrayList<>();
    private final Map<Entity, StaticCollider> byEntity = new HashMap<>();

    public CollisionWorld(World world) {
        this.world = Objects.requireNonNull(world, "world");
    }

    public World world() {
        return world;
    }

    /** Reconstruye todos los colliders a partir de Transform/MatrixTransform + BoxCollider. */
    public void rebuild() {
        colliders.clear();
        byEntity.clear();
        for (Entity entity : world.query(BoxCollider.class)) {
            upsert(entity);
        }
    }

    /** Añade, actualiza o quita el collider de una entidad. */
    public void upsert(Entity entity) {
        remove(entity);
        BoxCollider collider = world.get(entity, BoxCollider.class);
        if (collider == null) {
            return;
        }
        Mat4 matrix = WorldMatrices.matrixOf(world, entity);
        if (matrix == null) {
            EngineLog.warn("collision", "la entidad " + entity
                    + " tiene BoxCollider pero no MatrixTransform ni Transform");
            return;
        }
        add(entity, matrix, collider.offsetBounds(), collider.layer(), collider.trigger());
    }

    /** Quita un collider por entidad. */
    public void remove(Entity entity) {
        StaticCollider previous = byEntity.remove(entity);
        if (previous != null) {
            colliders.remove(previous);
        }
    }

    /**
     * Añade un collider explícito, sin pasar por el ECS. Útil para tests y para
     * consumidores que construyen la matriz a mano.
     */
    public void add(Entity entity, Mat4 matrix, Aabb localBounds, int layer, boolean trigger) {
        Objects.requireNonNull(entity, "entity");
        Objects.requireNonNull(matrix, "matrix");
        Objects.requireNonNull(localBounds, "localBounds");
        if (layer == 0) {
            throw new IllegalArgumentException("La capa del collider no puede ser 0");
        }
        remove(entity);
        Mat4 inverse = matrix.inverse();
        StaticCollider collider = new StaticCollider(
                entity,
                localBounds,
                matrix,
                inverse,
                inverse.transpose(),
                OrientedBox.from(matrix, localBounds),
                layer,
                trigger
        );
        colliders.add(collider);
        byEntity.put(entity, collider);
    }

    public int colliderCount() {
        return colliders.size();
    }

    /**
     * Lanza un rayo y devuelve el impacto más cercano.
     *
     * @param origin      origen en mundo
     * @param direction   dirección; no hace falta normalizarla
     * @param maxDistance distancia máxima
     * @param layerMask   capas incluidas
     */
    public Optional<RayHit> raycast(Vec3 origin, Vec3 direction, float maxDistance, int layerMask) {
        if (maxDistance < 0 || !Float.isFinite(maxDistance)) {
            throw new IllegalArgumentException("maxDistance debe ser finito y >= 0: " + maxDistance);
        }
        Ray ray = new Ray(origin, direction);
        RayHit best = null;
        float bestDistance = maxDistance;

        for (StaticCollider collider : colliders) {
            if ((collider.layer & layerMask) == 0) {
                continue;
            }
            float broadDistance = rayAabb(ray, collider.box.worldBounds(), bestDistance);
            if (broadDistance < 0) {
                continue;
            }
            LocalHit localHit = rayLocal(ray, collider, bestDistance);
            if (localHit == null || localHit.distance > bestDistance) {
                continue;
            }
            bestDistance = localHit.distance;
            Vec3 point = ray.origin().add(ray.direction().scale(localHit.distance));
            Vec3 normal = collider.inverseTranspose.transformDirection(localHit.normal).normalize();
            if (normal.lengthSquared() < EPSILON) {
                normal = new Vec3(0, 1, 0);
            }
            best = new RayHit(collider.entity, localHit.distance, point, normal, collider.layer);
        }
        return Optional.ofNullable(best);
    }

    /** Entidades cuyas cajas se solapan con la caja indicada. */
    public List<Entity> overlaps(Mat4 matrix, Aabb localBounds, int layerMask) {
        Objects.requireNonNull(matrix, "matrix");
        Objects.requireNonNull(localBounds, "localBounds");
        OrientedBox body = OrientedBox.from(matrix, localBounds);
        Aabb bodyBounds = body.worldBounds();
        Set<Entity> result = new LinkedHashSet<>();
        for (StaticCollider collider : colliders) {
            if ((collider.layer & layerMask) == 0) {
                continue;
            }
            if (!bodyBounds.intersects(collider.box.worldBounds())) {
                continue;
            }
            if (body.penetration(collider.box).isPresent()) {
                result.add(collider.entity);
            }
        }
        return List.copyOf(result);
    }

    /** ¿El cuerpo está apoyado sobre una superficie sólida? */
    public boolean isGrounded(Mat4 matrix, Aabb localBounds, int layerMask) {
        OrientedBox body = OrientedBox.from(matrix, localBounds);
        Contact contact = deepest(body.translated(new Vec3(0, -GROUND_PROBE, 0)), layerMask);
        return contact != null && contact.penetration.normal().y() > 0.7f;
    }

    /**
     * Mueve un cuerpo con subpasos, deslizamiento y escalón opcional.
     *
     * @param bodyMatrix matriz del cuerpo
     * @param bodyLocal  caja local del cuerpo
     * @param delta      desplazamiento deseado
     * @param settings   parámetros de resolución
     */
    public MoveResult move(Mat4 bodyMatrix, Aabb bodyLocal, Vec3 delta, MoveSettings settings) {
        Objects.requireNonNull(bodyMatrix, "bodyMatrix");
        Objects.requireNonNull(bodyLocal, "bodyLocal");
        Objects.requireNonNull(delta, "delta");
        Objects.requireNonNull(settings, "settings");
        if (!finite(delta)) {
            throw new IllegalArgumentException("El desplazamiento contiene valores no finitos");
        }

        OrientedBox original = OrientedBox.from(bodyMatrix, bodyLocal);
        Vec3 startCenter = original.center();
        Vec3 center = startCenter;

        boolean grounded = false;
        Vec3 groundNormal = Vec3.ZERO;
        Set<Entity> contacts = new LinkedHashSet<>();

        float maxComponent = maxAbsComponent(delta);
        int substeps = Math.max(1, (int) Math.ceil(maxComponent / settings.maxSubstep()));
        Vec3 step = delta.scale(1f / substeps);

        for (int substep = 0; substep < substeps; substep++) {
            Vec3 substepStart = center;
            Vec3 move = step;
            boolean resolved = false;

            for (int iteration = 0; iteration < settings.maxIterations(); iteration++) {
                Vec3 target = substepStart.add(move);
                OrientedBox targetBody = original.translated(target.sub(startCenter));
                Contact contact = deepest(targetBody, settings.layerMask());
                if (contact == null) {
                    center = target;
                    resolved = true;
                    break;
                }

                contacts.add(contact.entity);
                Penetration penetration = contact.penetration;
                if (penetration.normal().y() > 0.7f) {
                    grounded = true;
                    groundNormal = penetration.normal();
                }

                if (settings.stepHeight() > 0 && penetration.normal().y() < 0.5f) {
                    Vec3 raisedTarget = target.add(new Vec3(0, settings.stepHeight(), 0));
                    OrientedBox raisedBody = original.translated(raisedTarget.sub(startCenter));
                    if (deepest(raisedBody, settings.layerMask()) == null) {
                        center = raisedTarget;
                        resolved = true;
                        break;
                    }
                }

                Vec3 corrected = target.add(penetration.normal().scale(penetration.depth() + EPSILON));
                Vec3 applied = corrected.sub(substepStart);
                float intoSurface = applied.dot(penetration.normal());
                if (intoSurface < 0) {
                    applied = applied.sub(penetration.normal().scale(intoSurface));
                }
                if (applied.lengthSquared() < EPSILON * EPSILON) {
                    center = corrected;
                    resolved = true;
                    break;
                }
                move = applied;
            }

            if (!resolved) {
                center = substepStart.add(move);
            }
        }

        if (!grounded) {
            OrientedBox finalBody = original.translated(center.sub(startCenter));
            Contact floor = deepest(finalBody.translated(new Vec3(0, -GROUND_PROBE, 0)),
                    settings.layerMask());
            if (floor != null && floor.penetration.normal().y() > 0.7f) {
                grounded = true;
                groundNormal = floor.penetration.normal();
                contacts.add(floor.entity);
            }
        }

        return new MoveResult(center.sub(startCenter), grounded, groundNormal, List.copyOf(contacts));
    }

    private Contact deepest(OrientedBox body, int layerMask) {
        Contact best = null;
        for (StaticCollider collider : colliders) {
            if (collider.trigger || (collider.layer & layerMask) == 0) {
                continue;
            }
            Optional<Penetration> penetration = body.penetration(collider.box);
            if (penetration.isEmpty()) {
                continue;
            }
            Penetration value = penetration.get();
            if (best == null || value.depth() > best.penetration.depth()) {
                best = new Contact(collider.entity, value);
            }
        }
        return best;
    }

    private static LocalHit rayLocal(Ray ray, StaticCollider collider, float maxDistance) {
        Vec3 origin = collider.inverse.transformPoint(ray.origin());
        Vec3 direction = collider.inverse.transformDirection(ray.direction());
        Aabb bounds = collider.localBounds;

        float tMin = 0;
        float tMax = maxDistance;
        int entryAxis = -1;
        int entrySign = 0;

        if (Math.abs(direction.x()) < EPSILON) {
            if (origin.x() < bounds.min().x() || origin.x() > bounds.max().x()) {
                return null;
            }
        } else {
            float t1 = (bounds.min().x() - origin.x()) / direction.x();
            float t2 = (bounds.max().x() - origin.x()) / direction.x();
            if (t1 > t2) {
                float swap = t1;
                t1 = t2;
                t2 = swap;
            }
            if (t1 > tMin) {
                tMin = t1;
                entryAxis = 0;
                entrySign = direction.x() > 0 ? -1 : 1;
            }
            tMax = Math.min(tMax, t2);
        }
        if (Math.abs(direction.y()) < EPSILON) {
            if (origin.y() < bounds.min().y() || origin.y() > bounds.max().y()) {
                return null;
            }
        } else {
            float t1 = (bounds.min().y() - origin.y()) / direction.y();
            float t2 = (bounds.max().y() - origin.y()) / direction.y();
            if (t1 > t2) {
                float swap = t1;
                t1 = t2;
                t2 = swap;
            }
            if (t1 > tMin) {
                tMin = t1;
                entryAxis = 1;
                entrySign = direction.y() > 0 ? -1 : 1;
            }
            tMax = Math.min(tMax, t2);
        }
        if (Math.abs(direction.z()) < EPSILON) {
            if (origin.z() < bounds.min().z() || origin.z() > bounds.max().z()) {
                return null;
            }
        } else {
            float t1 = (bounds.min().z() - origin.z()) / direction.z();
            float t2 = (bounds.max().z() - origin.z()) / direction.z();
            if (t1 > t2) {
                float swap = t1;
                t1 = t2;
                t2 = swap;
            }
            if (t1 > tMin) {
                tMin = t1;
                entryAxis = 2;
                entrySign = direction.z() > 0 ? -1 : 1;
            }
            tMax = Math.min(tMax, t2);
        }

        if (tMin > tMax || tMax < 0 || tMin > maxDistance) {
            return null;
        }

        Vec3 normal;
        if (entryAxis < 0) {
            normal = direction.negate().normalize();
        } else {
            normal = switch (entryAxis) {
                case 0 -> new Vec3(entrySign, 0, 0);
                case 1 -> new Vec3(0, entrySign, 0);
                default -> new Vec3(0, 0, entrySign);
            };
        }
        return new LocalHit(tMin, normal);
    }

    private static float rayAabb(Ray ray, Aabb box, float maxDistance) {
        float tMin = 0;
        float tMax = maxDistance;
        for (int axis = 0; axis < 3; axis++) {
            float origin = component(ray.origin(), axis);
            float direction = component(ray.direction(), axis);
            float min = component(box.min(), axis);
            float max = component(box.max(), axis);
            if (Math.abs(direction) < EPSILON) {
                if (origin < min || origin > max) {
                    return -1;
                }
            } else {
                float t1 = (min - origin) / direction;
                float t2 = (max - origin) / direction;
                if (t1 > t2) {
                    float swap = t1;
                    t1 = t2;
                    t2 = swap;
                }
                tMin = Math.max(tMin, t1);
                tMax = Math.min(tMax, t2);
                if (tMin > tMax) {
                    return -1;
                }
            }
        }
        return tMax < 0 ? -1 : tMin;
    }

    private static float component(Vec3 vector, int axis) {
        return switch (axis) {
            case 0 -> vector.x();
            case 1 -> vector.y();
            default -> vector.z();
        };
    }

    private static float maxAbsComponent(Vec3 vector) {
        return Math.max(Math.abs(vector.x()), Math.max(Math.abs(vector.y()), Math.abs(vector.z())));
    }

    private static boolean finite(Vec3 vector) {
        return Float.isFinite(vector.x()) && Float.isFinite(vector.y()) && Float.isFinite(vector.z());
    }

    private record StaticCollider(Entity entity, Aabb localBounds, Mat4 matrix, Mat4 inverse,
                                  Mat4 inverseTranspose, OrientedBox box, int layer, boolean trigger) {
    }

    private record Contact(Entity entity, Penetration penetration) {
    }

    private record LocalHit(float distance, Vec3 normal) {
    }
}
