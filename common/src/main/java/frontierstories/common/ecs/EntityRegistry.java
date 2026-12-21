package frontierstories.common.ecs;

import frontierstories.common.Identifier;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;

public class EntityRegistry {
    private final Set<Entity> entities = new LinkedHashSet<>();

    private final Set<Entity> view = Collections.unmodifiableSet(entities);

    private Consumer<Entity> onChange;

    public void onChange(Consumer<Entity> listener) {
        onChange = listener;
        for (var entity : entities) entity.onChange = listener;
    }

    public Iterable<Entity> entities() {
        return view;
    }

    public Entity createEntity() {
        return createEntity(null);
    }

    public Entity createEntity(Identifier prototypeId) {
        var entity = new Entity(prototypeId);
        restoreEntity(entity);
        return entity;
    }

    public boolean contains(Entity entity) {
        return entities.contains(entity);
    }

    public boolean removeEntity(Entity entity) {
        if (!entities.remove(entity)) return false;
        entity.onChange = null;
        if (onChange != null) onChange.accept(entity);
        return true;
    }

    public void restoreEntity(Entity entity) {
        if (!entities.add(entity)) return;
        entity.onChange = onChange;
        if (onChange != null) onChange.accept(entity);
    }

    public void clear() {
        if (onChange == null) {
            entities.clear();
            return;
        }
        for (var entity : entities.toArray(Entity[]::new)) removeEntity(entity);
    }
}
