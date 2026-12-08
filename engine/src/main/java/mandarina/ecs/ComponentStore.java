package mandarina.ecs;

import java.util.Objects;

/**
 * Almacén de componentes de un tipo concreto.
 *
 * <p>Es un array indexado por id de entidad, con la generación como marca de
 * presencia. {@code generations[id] == 0} significa "sin componente"; un valor
 * distinto debe coincidir con la generación de la entidad. Así una entidad
 * reciclada no hereda componentes de su vida anterior.
 */
final class ComponentStore<T> {

    private Object[] values = new Object[16];
    private int[] generations = new int[16];
    private int size;

    boolean has(Entity entity) {
        int id = entity.id();
        return id < generations.length && generations[id] == entity.generation();
    }

    boolean hasId(int id, int generation) {
        return id < generations.length && generations[id] == generation;
    }

    @SuppressWarnings("unchecked")
    T get(Entity entity) {
        return has(entity) ? (T) values[entity.id()] : null;
    }

    void put(Entity entity, T value) {
        Objects.requireNonNull(value, "componente");
        ensureCapacity(entity.id());
        int id = entity.id();
        if (generations[id] == 0) {
            size++;
        }
        generations[id] = entity.generation();
        values[id] = value;
    }

    @SuppressWarnings("unchecked")
    T remove(Entity entity) {
        if (!has(entity)) {
            return null;
        }
        int id = entity.id();
        T previous = (T) values[id];
        values[id] = null;
        generations[id] = 0;
        size--;
        return previous;
    }

    void removeById(int id) {
        if (id < generations.length && generations[id] != 0) {
            values[id] = null;
            generations[id] = 0;
            size--;
        }
    }

    int size() {
        return size;
    }

    private void ensureCapacity(int id) {
        if (id < values.length) {
            return;
        }
        int capacity = values.length;
        while (capacity <= id) {
            capacity *= 2;
        }
        Object[] newValues = new Object[capacity];
        int[] newGenerations = new int[capacity];
        System.arraycopy(values, 0, newValues, 0, values.length);
        System.arraycopy(generations, 0, newGenerations, 0, generations.length);
        values = newValues;
        generations = newGenerations;
    }
}
