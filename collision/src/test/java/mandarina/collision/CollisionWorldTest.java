package mandarina.collision;

import mandarina.ecs.Entity;
import mandarina.ecs.MatrixTransform;
import mandarina.ecs.World;
import mandarina.math.Mat4;
import mandarina.math.Transform;
import mandarina.math.Vec3;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CollisionWorldTest {

    private World world;
    private CollisionWorld collision;

    @BeforeEach
    void setUp() {
        world = new World();
        collision = new CollisionWorld(world);
    }

    @Test
    void raycastRespectsTranslationAndScale() {
        Entity box = box(Mat4.translation(new Vec3(0, 0, 5))
                .multiply(Mat4.scale(new Vec3(2, 2, 2))), new Vec3(1, 1, 1), 1, false);

        RayHit hit = collision.raycast(new Vec3(0, 0, 0), new Vec3(0, 0, 1), 20, MoveSettings.ALL_LAYERS)
                .orElseThrow();

        assertEquals(box, hit.entity());
        assertEquals(3f, hit.distance(), 0.001f);
        assertEquals(-1f, hit.normal().z(), 0.001f);
        assertEquals(0f, hit.point().x(), 0.001f);
        assertEquals(0f, hit.point().y(), 0.001f);
    }

    @Test
    void raycastRespectsRotation() {
        box(Mat4.translation(new Vec3(0, 0, 5)).multiply(Mat4.rotationY((float) Math.PI / 4)),
                new Vec3(1, 1, 1), 1, false);

        RayHit hit = collision.raycast(new Vec3(0, 0, 0), new Vec3(0, 0, 1), 20, MoveSettings.ALL_LAYERS)
                .orElseThrow();

        // Un cubo de semilado 1 girado 45° presenta una cara a ~1.414 del centro.
        assertTrue(hit.distance() > 3.5f && hit.distance() < 3.7f,
                "distancia inesperada: " + hit.distance());
        assertTrue(hit.normal().dot(new Vec3(0, 0, 1)) < 0);
    }

    @Test
    void overlapUsesTheOrientedBoxNotOnlyItsWorldAabb() {
        box(Mat4.rotationY((float) Math.PI / 4), new Vec3(1, 1, 1), 1, false);
        Aabb probe = Aabb.fromCenter(Vec3.ZERO, new Vec3(0.1f, 0.1f, 0.1f));

        // (1.3, 0.5) está dentro del AABB mundial pero fuera del rombo rotado.
        assertTrue(collision.overlaps(Mat4.translation(new Vec3(1.3f, 0, 0.5f)), probe,
                MoveSettings.ALL_LAYERS).isEmpty());
        // (0.7, 0.7) está dentro del rombo.
        assertFalse(collision.overlaps(Mat4.translation(new Vec3(0.7f, 0, 0.7f)), probe,
                MoveSettings.ALL_LAYERS).isEmpty());
    }

    @Test
    void moveStopsOnTheFloorAndReportsGrounded() {
        box(Mat4.translation(new Vec3(0, -0.5f, 0)),
                new Vec3(10, 0.5f, 10), 1, false);
        Aabb body = Aabb.fromCenter(Vec3.ZERO, new Vec3(0.5f, 1, 0.5f));

        MoveResult result = collision.move(
                Mat4.translation(new Vec3(0, 2, 0)),
                body,
                new Vec3(0, -2, 0),
                MoveSettings.defaults()
        );

        assertEquals(-1f, result.translation().y(), 0.03f);
        assertTrue(result.grounded());
        assertEquals(1f, result.groundNormal().y(), 0.1f);
        assertTrue(collision.isGrounded(Mat4.translation(new Vec3(0, 1, 0)), body,
                MoveSettings.ALL_LAYERS));
    }

    @Test
    void moveStopsAtAWallAndCanSlideAlongIt() {
        Entity wall = box(Mat4.translation(new Vec3(2, 0, 0)),
                new Vec3(1, 2, 5), 1, false);
        Aabb body = Aabb.fromCenter(Vec3.ZERO, new Vec3(0.5f, 1, 0.5f));

        MoveResult straight = collision.move(
                Mat4.translation(new Vec3(0, 0, 0)),
                body,
                new Vec3(3, 0, 0),
                MoveSettings.defaults()
        );
        assertTrue(straight.translation().x() < 0.55f,
                "el cuerpo atravesó la pared: " + straight.translation());
        assertTrue(straight.contacts().contains(wall));

        MoveResult diagonal = collision.move(
                Mat4.translation(new Vec3(0, 0, 0)),
                body,
                new Vec3(3, 0, 2),
                MoveSettings.defaults()
        );
        assertTrue(diagonal.translation().x() < 0.55f);
        assertTrue(diagonal.translation().z() > 1.5f,
                "el deslizamiento perdió el movimiento lateral: " + diagonal.translation());
    }

    @Test
    void stepHeightAllowsClimbingALowBox() {
        box(Mat4.translation(new Vec3(2, 0.1f, 0)),
                new Vec3(1, 0.1f, 5), 1, false);
        Aabb body = Aabb.fromCenter(Vec3.ZERO, new Vec3(0.5f, 1, 0.5f));

        MoveResult result = collision.move(
                Mat4.translation(new Vec3(0, 1, 0)),
                body,
                new Vec3(2, 0, 0),
                MoveSettings.builder().stepHeight(0.3f).build()
        );

        assertTrue(result.translation().x() > 1.5f,
                "no avanzó tras el escalón: " + result.translation());
        assertTrue(result.translation().y() > 0.2f,
                "no subió el escalón: " + result.translation());
    }

    @Test
    void layersSelectWhatBlocksAndWhatIsHit() {
        Entity wall = box(Mat4.translation(new Vec3(2, 0, 0)),
                new Vec3(1, 2, 5), 2, false);
        Aabb body = Aabb.fromCenter(Vec3.ZERO, new Vec3(0.5f, 1, 0.5f));

        MoveResult ignoring = collision.move(
                Mat4.translation(Vec3.ZERO), body, new Vec3(3, 0, 0),
                MoveSettings.builder().layerMask(1).build()
        );
        assertEquals(3f, ignoring.translation().x(), 0.03f);

        MoveResult blocking = collision.move(
                Mat4.translation(Vec3.ZERO), body, new Vec3(3, 0, 0),
                MoveSettings.builder().layerMask(2).build()
        );
        assertTrue(blocking.translation().x() < 0.55f);
        assertTrue(blocking.contacts().contains(wall));

        assertTrue(collision.raycast(Vec3.ZERO, new Vec3(1, 0, 0), 10, 1).isEmpty());
        assertTrue(collision.raycast(Vec3.ZERO, new Vec3(1, 0, 0), 10, 2).isPresent());
    }

    @Test
    void triggersDoNotBlockButAreDetected() {
        Entity trigger = box(Mat4.translation(new Vec3(2, 0, 0)),
                new Vec3(1, 2, 5), 1, true);
        Aabb body = Aabb.fromCenter(Vec3.ZERO, new Vec3(0.5f, 1, 0.5f));

        MoveResult result = collision.move(
                Mat4.translation(Vec3.ZERO), body, new Vec3(3, 0, 0),
                MoveSettings.defaults()
        );
        assertEquals(3f, result.translation().x(), 0.03f);

        assertTrue(collision.overlaps(Mat4.translation(new Vec3(1, 0, 0)), body,
                MoveSettings.ALL_LAYERS).contains(trigger));
    }

    @Test
    void rebuildAndUpsertFollowTheEcsTransform() {        Entity entity = world.create();
        world.add(entity, new MatrixTransform(Mat4.translation(new Vec3(0, 0, 5))));
        world.add(entity, new BoxCollider(new Aabb(new Vec3(-1, -1, -1), new Vec3(1, 1, 1))));
        collision.rebuild();

        assertTrue(collision.raycast(new Vec3(0, 0, 0), new Vec3(0, 0, 1), 20, 1).isPresent());

        world.add(entity, new MatrixTransform(Mat4.translation(new Vec3(0, 0, 20))));
        collision.upsert(entity);

        assertTrue(collision.raycast(new Vec3(0, 0, 0), new Vec3(0, 0, 1), 15, 1).isEmpty());
        assertEquals(19f, collision.raycast(new Vec3(0, 0, 0), new Vec3(0, 0, 1), 30, 1)
                .orElseThrow().distance(), 0.01f);

        collision.remove(entity);
        assertTrue(collision.raycast(new Vec3(0, 0, 0), new Vec3(0, 0, 1), 30, 1).isEmpty());
    }

    @Test
    void rebuildFallsBackToTransform() {
        Entity entity = world.create();
        world.add(entity, new Transform(new Vec3(0, 0, 5)));
        world.add(entity, new BoxCollider(new Aabb(new Vec3(-1, -1, -1), new Vec3(1, 1, 1))));
        collision.rebuild();

        assertTrue(collision.raycast(new Vec3(0, 0, 0), new Vec3(0, 0, 1), 20, 1).isPresent());
    }

    @Test
    void moveWithoutCollidersIsFree() {
        Aabb body = Aabb.fromCenter(Vec3.ZERO, new Vec3(0.5f, 1, 0.5f));

        MoveResult result = collision.move(Mat4.identity(), body, new Vec3(1, 2, 3),
                MoveSettings.defaults());

        assertEquals(1f, result.translation().x(), 1e-4f);
        assertEquals(2f, result.translation().y(), 1e-4f);
        assertEquals(3f, result.translation().z(), 1e-4f);
        assertFalse(result.grounded());
    }

    private Entity box(Mat4 matrix, Vec3 halfExtents, int layer, boolean trigger) {
        Entity entity = world.create();
        collision.add(entity, matrix, Aabb.fromCenter(Vec3.ZERO, halfExtents), layer, trigger);
        return entity;
    }
}
