package frontierstories.common.ecs;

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
        var entity = new Entity();
        entities.add(entity);
        return entity;
    }

    public boolean removeEntity(Entity entity) {
        return entities.remove(entity);
    }

    public void clear() {
        entities.clear();
    }
}
