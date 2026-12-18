package frontierstories.common.ecs;

import frontierstories.common.Identifier;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public class EntityRegistry {
    private final Set<Entity> entities = new LinkedHashSet<>();

    private final Set<Entity> view = Collections.unmodifiableSet(entities);

    public Iterable<Entity> entities() {
        return view;
    }

    public Entity createEntity() {
        return createEntity(null);
    }

    public Entity createEntity(Identifier prototypeId) {
        var entity = new Entity(prototypeId);
        entities.add(entity);
        return entity;
    }

    public boolean contains(Entity entity) {
        return entities.contains(entity);
    }

    public boolean removeEntity(Entity entity) {
        return entities.remove(entity);
    }

    public void restoreEntity(Entity entity) {
        entities.add(entity);
    }

    public void clear() {
        entities.clear();
    }
}
