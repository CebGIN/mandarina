package mandarina.ecs;

import mandarina.math.Mat4;
import mandarina.math.Transform;
import mandarina.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WorldMatricesTest {

    @Test
    void matrixTransformWinsOverTransform() {
        World world = new World();
        Entity entity = world.create();
        Mat4 matrix = Mat4.translation(new Vec3(10, 0, 0));
        world.add(entity, new MatrixTransform(matrix));
        world.add(entity, new Transform(new Vec3(1, 2, 3)));

        assertEquals(matrix, WorldMatrices.matrixOf(world, entity));
    }

    @Test
    void fallsBackToTransform() {
        World world = new World();
        Entity entity = world.create();
        Transform transform = new Transform(new Vec3(1, 2, 3));
        world.add(entity, transform);

        assertEquals(transform.toMatrix(), WorldMatrices.matrixOf(world, entity));
    }

    @Test
    void returnsNullWithoutSpatialComponent() {
        World world = new World();
        Entity entity = world.create();

        assertNull(WorldMatrices.matrixOf(world, entity));
    }

    @Test
    void buildsMatrixFromTransform() {
        Transform transform = new Transform(new Vec3(1, 2, 3));
        MatrixTransform matrix = MatrixTransform.from(transform);

        assertEquals(transform.toMatrix(), matrix.matrix());
    }

    @Test
    void interpolatedMatrixFallsBackToCurrentWithoutPrevious() {
        World world = new World();
        Entity entity = world.create();
        Transform transform = new Transform(new Vec3(7, 8, 9));
        world.add(entity, transform);

        assertEquals(transform.toMatrix(), WorldMatrices.interpolatedMatrix(world, entity, 0.5f));
    }

    @Test
    void interpolatedMatrixUsesTheSnapshot() {
        World world = new World();
        Entity entity = world.create();
        world.add(entity, new Transform(new Vec3(0, 0, 0)));
        world.add(entity, new PreviousTransform(new Transform(new Vec3(0, 0, 0))));
        world.add(entity, new Transform(new Vec3(10, 0, 0)));

        assertEquals(new Transform(new Vec3(5, 0, 0)).toMatrix(),
                WorldMatrices.interpolatedMatrix(world, entity, 0.5f));
    }

    @Test
    void interpolatedMatrixRejectsNonFiniteAlpha() {
        World world = new World();
        Entity entity = world.create();
        world.add(entity, new Transform(new Vec3(1, 0, 0)));

        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> WorldMatrices.interpolatedMatrix(world, entity, Float.NaN));
    }
}
