package mandarina.ecs;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldTest {

    record Position(int x, int y) {
    }

    record Velocity(int x, int y) {
    }

    @Test
    void createsAndDestroysEntities() {
        World world = new World();
        Entity entity = world.create();

        assertTrue(world.isAlive(entity));
        assertEquals(1, world.entityCount());

        world.destroy(entity);

        assertFalse(world.isAlive(entity));
        assertEquals(0, world.entityCount());
    }

    @Test
    void addsReplacesAndRemovesComponents() {
        World world = new World();
        Entity entity = world.create();

        world.add(entity, new Position(1, 2));
        assertEquals(new Position(1, 2), world.get(entity, Position.class));
        assertTrue(world.has(entity, Position.class));

        world.add(entity, new Position(3, 4));
        assertEquals(new Position(3, 4), world.get(entity, Position.class));
        assertEquals(1, world.componentCount(Position.class));

        Position removed = world.remove(entity, Position.class);
        assertEquals(new Position(3, 4), removed);
        assertNull(world.get(entity, Position.class));
        assertEquals(0, world.componentCount(Position.class));
    }

    @Test
    void queryReturnsOnlyEntitiesWithAllComponents() {
        World world = new World();
        Entity both = world.create();
        Entity onlyPosition = world.create();
        Entity none = world.create();

        world.add(both, new Position(1, 1));
        world.add(both, new Velocity(1, 0));
        world.add(onlyPosition, new Position(2, 2));

        assertEquals(List.of(both), world.query(Position.class, Velocity.class));
        assertEquals(2, world.query(Position.class).size());
        assertEquals(3, world.query().size());
        assertFalse(world.query(Velocity.class).contains(none));
    }

    @Test
    void destroyedEntityLosesComponentsAndStaleReferencesFail() {
        World world = new World();
        Entity entity = world.create();
        world.add(entity, new Position(1, 2));

        world.destroy(entity);

        assertNull(world.get(entity, Position.class));
        assertThrows(IllegalArgumentException.class, () -> world.add(entity, new Position(3, 4)));
        assertThrows(IllegalArgumentException.class, () -> world.require(entity, Position.class));
        assertEquals(0, world.componentCount(Position.class));
    }

    @Test
    void reusedIdHasANewGeneration() {
        World world = new World();
        Entity first = world.create();
        world.destroy(first);

        Entity second = world.create();

        assertEquals(first.id(), second.id());
        assertNotEquals(first.generation(), second.generation());
        assertFalse(world.isAlive(first));
        assertTrue(world.isAlive(second));
    }

    @Test
    void queryIsASnapshotSafeToMutate() {
        World world = new World();
        Entity first = world.create();
        Entity second = world.create();
        world.add(first, new Position(1, 1));
        world.add(second, new Position(2, 2));

        List<Entity> snapshot = world.query(Position.class);
        world.destroy(first);
        world.add(second, new Position(3, 3));

        assertEquals(2, snapshot.size());
        assertFalse(world.isAlive(first));
        assertEquals(new Position(3, 3), world.get(second, Position.class));
    }

    @Test
    void requireFailsWithAUsefulError() {
        World world = new World();
        Entity entity = world.create();

        MissingComponentException error = assertThrows(MissingComponentException.class,
                () -> world.require(entity, Position.class));
        assertTrue(error.getMessage().contains("Position"));
        assertTrue(error.getMessage().contains(entity.toString()));
    }

    @Test
    void findIsOptionalAndClearResetsEverything() {
        World world = new World();
        Entity entity = world.create();
        world.add(entity, new Position(1, 2));

        assertTrue(world.find(entity, Position.class).isPresent());
        assertTrue(world.find(entity, Velocity.class).isEmpty());

        world.clear();

        assertEquals(0, world.entityCount());
        assertFalse(world.isAlive(entity));
        assertEquals(0, world.componentCount(Position.class));
        assertTrue(world.componentTypes().isEmpty());
    }
}
