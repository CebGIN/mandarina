package mandarina.ecs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * El estado del juego: entidades, componentes y consultas.
 *
 * <p>Un componente puede ser cualquier clase; el tipo usado como clave es el
 * que se pasa a {@link #add(Entity, Class, Object)}. Hay un almacén por tipo.
 * Las consultas devuelven una <em>instantánea</em> de entidades, así que se
 * puede destruir o modificar componentes mientras se recorre el resultado.
 *
 * <h2>Concurrencia</h2>
 * <p>El mundo no es seguro entre hilos. Dos sistemas que compartan prioridad
 * corren en paralelo y no deben tocar las mismas entidades; para compartir
 * estado, usa prioridades distintas (orden estricto) o sincroniza por tu
 * cuenta. Es el mismo contrato del bucle, aplicado a los datos.
 */
public final class World {

    private static final int INITIAL_CAPACITY = 16;

    private final Map<Class<?>, ComponentStore<?>> stores = new LinkedHashMap<>();
    private boolean[] alive = new boolean[INITIAL_CAPACITY];
    private int[] generations = new int[INITIAL_CAPACITY];
    private int[] freeIds = new int[INITIAL_CAPACITY];
    private int freeCount;
    private int nextId;
    private int aliveCount;

    /** Crea una entidad viva. Reutiliza ids libres con una generación nueva. */
    public Entity create() {
        int id;
        if (freeCount > 0) {
            id = freeIds[--freeCount];
        } else {
            id = nextId++;
            ensureCapacity(id);
            generations[id] = 1;
        }
        alive[id] = true;
        aliveCount++;
        return new Entity(id, generations[id]);
    }

    /**
     * Destruye la entidad y todos sus componentes. Una referencia vieja deja de
     * ser válida, incluso si el id se reutiliza después.
     */
    public void destroy(Entity entity) {
        if (!isAlive(entity)) {
            return;
        }
        int id = entity.id();
        alive[id] = false;
        for (ComponentStore<?> store : stores.values()) {
            store.removeById(id);
        }
        aliveCount--;

        if (generations[id] == Integer.MAX_VALUE) {
            // Desbordamiento teórico: no reutilizamos el id. Preferible a
            // entregar una generación repetida.
            return;
        }
        generations[id]++;
        if (freeCount == freeIds.length) {
            int[] grown = new int[freeIds.length * 2];
            System.arraycopy(freeIds, 0, grown, 0, freeIds.length);
            freeIds = grown;
        }
        freeIds[freeCount++] = id;
    }

    public boolean isAlive(Entity entity) {
        if (entity == null) {
            return false;
        }
        int id = entity.id();
        return id < alive.length && alive[id] && generations[id] == entity.generation();
    }

    public int entityCount() {
        return aliveCount;
    }

    /**
     * Añade o reemplaza un componente.
     *
     * @throws IllegalArgumentException si la entidad no está viva o el componente es nulo
     */
    public <T> void add(Entity entity, Class<T> type, T component) {
        requireAlive(entity);
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(component, "component");
        store(type, true).put(entity, component);
    }

    /** Variante que usa {@code component.getClass()} como tipo del componente. */
    public <T> void add(Entity entity, T component) {
        Objects.requireNonNull(component, "component");
        @SuppressWarnings("unchecked")
        Class<T> type = (Class<T>) component.getClass();
        add(entity, type, component);
    }

    /** Devuelve el componente o {@code null} si no existe. */
    public <T> T get(Entity entity, Class<T> type) {
        if (!isAlive(entity)) {
            return null;
        }
        ComponentStore<T> store = store(type, false);
        return store == null ? null : store.get(entity);
    }

    public <T> Optional<T> find(Entity entity, Class<T> type) {
        return Optional.ofNullable(get(entity, type));
    }

    /** Como {@link #get}, pero falla si falta el componente. */
    public <T> T require(Entity entity, Class<T> type) {
        requireAlive(entity);
        T component = get(entity, type);
        if (component == null) {
            throw new MissingComponentException(entity, type);
        }
        return component;
    }

    public <T> boolean has(Entity entity, Class<T> type) {
        return get(entity, type) != null;
    }

    /** Quita y devuelve el componente, o {@code null} si no estaba. */
    public <T> T remove(Entity entity, Class<T> type) {
        if (!isAlive(entity)) {
            return null;
        }
        ComponentStore<T> store = store(type, false);
        return store == null ? null : store.remove(entity);
    }

    /**
     * Entidades que tienen todos los componentes indicados. Sin tipos devuelve
     * todas las entidades vivas. El resultado es una instantánea: modificarlo
     * no afecta al mundo y el mundo puede cambiar mientras se recorre.
     */
    public List<Entity> query(Class<?>... componentTypes) {
        Objects.requireNonNull(componentTypes, "componentTypes");
        List<Entity> result = new ArrayList<>();
        for (int id = 0; id < nextId; id++) {
            if (!alive[id]) {
                continue;
            }
            int generation = generations[id];
            boolean matches = true;
            for (Class<?> type : componentTypes) {
                ComponentStore<?> store = stores.get(type);
                if (store == null || !store.hasId(id, generation)) {
                    matches = false;
                    break;
                }
            }
            if (matches) {
                result.add(new Entity(id, generation));
            }
        }
        return Collections.unmodifiableList(result);
    }

    /** Todas las entidades vivas. */
    public List<Entity> entities() {
        return query();
    }

    /** Tipos de componente que tienen al menos un almacén creado. */
    public Set<Class<?>> componentTypes() {
        return Set.copyOf(stores.keySet());
    }

    /** Cantidad de entidades con un componente concreto. */
    public int componentCount(Class<?> type) {
        ComponentStore<?> store = stores.get(type);
        return store == null ? 0 : store.size();
    }

    /** Vacía el mundo: entidades, componentes y generaciones. */
    public void clear() {
        stores.clear();
        alive = new boolean[INITIAL_CAPACITY];
        generations = new int[INITIAL_CAPACITY];
        freeIds = new int[INITIAL_CAPACITY];
        freeCount = 0;
        nextId = 0;
        aliveCount = 0;
    }

    private void requireAlive(Entity entity) {
        Objects.requireNonNull(entity, "entity");
        if (!isAlive(entity)) {
            throw new IllegalArgumentException("La entidad " + entity + " no está viva");
        }
    }

    @SuppressWarnings("unchecked")
    private <T> ComponentStore<T> store(Class<T> type, boolean create) {
        ComponentStore<?> store = stores.get(type);
        if (store == null && create) {
            store = new ComponentStore<>();
            stores.put(type, store);
        }
        return (ComponentStore<T>) store;
    }

    private void ensureCapacity(int id) {
        if (id < alive.length) {
            return;
        }
        int capacity = alive.length;
        while (capacity <= id) {
            capacity *= 2;
        }
        boolean[] newAlive = new boolean[capacity];
        int[] newGenerations = new int[capacity];
        System.arraycopy(alive, 0, newAlive, 0, alive.length);
        System.arraycopy(generations, 0, newGenerations, 0, generations.length);
        alive = newAlive;
        generations = newGenerations;
    }
}
