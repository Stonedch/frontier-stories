package com.stonedch.frontierstories.ecs;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class World {
    private final Set<Entity> entities = new LinkedHashSet<>();
    private final Set<Entity> entityView = Collections.unmodifiableSet(entities);
    private final List<System> systems;

    public World(System... systems) {
        this.systems = List.of(systems);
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

    public void update(float delta) {
        for (int i = 0; i < systems.size(); i++) {
            systems.get(i).update(entityView, delta);
        }
    }
}
