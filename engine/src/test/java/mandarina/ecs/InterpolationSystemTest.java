package mandarina.ecs;

import mandarina.core.StepContext;
import mandarina.math.Mat4;
import mandarina.math.Transform;
import mandarina.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InterpolationSystemTest {

    private static final StepContext STEP = new StepContext(0, 0, 1, 1.0 / 60.0, 0);

    @Test
    void snapshotsTheStateBeforeGameSystemsChangeIt() {
        World world = new World();
        Entity entity = world.create();
        Transform transform = new Transform(new Vec3(0, 0, 0));
        world.add(entity, transform);

        InterpolationSystem system = new InterpolationSystem();
        system.onFixedStep(world, STEP);

        transform.position = new Vec3(10, 0, 0);

        assertEquals(new Transform(new Vec3(0, 0, 0)).toMatrix(),
                WorldMatrices.interpolatedMatrix(world, entity, 0f));
        assertEquals(new Transform(new Vec3(5, 0, 0)).toMatrix(),
                WorldMatrices.interpolatedMatrix(world, entity, 0.5f));
        assertEquals(new Transform(new Vec3(10, 0, 0)).toMatrix(),
                WorldMatrices.interpolatedMatrix(world, entity, 1f));
    }

    @Test
    void updatesTheSnapshotOnEachStep() {
        World world = new World();
        Entity entity = world.create();
        Transform transform = new Transform(new Vec3(0, 0, 0));
        world.add(entity, transform);

        InterpolationSystem system = new InterpolationSystem();
        system.onFixedStep(world, STEP);
        transform.position = new Vec3(10, 0, 0);

        system.onFixedStep(world, STEP);
        transform.position = new Vec3(20, 0, 0);

        assertEquals(new Transform(new Vec3(15, 0, 0)).toMatrix(),
                WorldMatrices.interpolatedMatrix(world, entity, 0.5f));
    }

    @Test
    void ignoresEntitiesWithoutTransform() {
        World world = new World();
        Entity entity = world.create();
        InterpolationSystem system = new InterpolationSystem();

        system.onFixedStep(world, STEP);

        org.junit.jupiter.api.Assertions.assertNull(world.get(entity, PreviousTransform.class));
    }

    @Test
    void matrixTransformKeepsPrecedenceAndIsNotInterpolated() {
        World world = new World();
        Entity entity = world.create();
        Mat4 matrix = Mat4.translation(new Vec3(4, 0, 0));
        world.add(entity, new MatrixTransform(matrix));
        world.add(entity, new Transform(new Vec3(0, 0, 0)));
        world.add(entity, new PreviousTransform(new Transform(new Vec3(0, 0, 0))));

        assertEquals(matrix, WorldMatrices.interpolatedMatrix(world, entity, 0.5f));
    }
}
