package com.stonedch.frontierstories.ecs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class World {
    private final Set<Entity> entities = new LinkedHashSet<>();
    private final Set<Entity> entityView = Collections.unmodifiableSet(entities);
    private final List<System> systems = new ArrayList<>();

    public World(System... systems) {
        this.systems.addAll(List.of(systems));
    }

    public void addSystem(System system) {
        systems.add(Objects.requireNonNull(system, "system"));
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
        for (int i = 0, count = systems.size(); i < count; i++) {
            systems.get(i).update(entityView, delta);
        }
    }
}
