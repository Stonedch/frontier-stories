package com.stonedch.frontierstories.ecs;

import com.stonedch.frontierstories.ecs.component.Component;
import com.stonedch.frontierstories.ecs.system.System;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class World {
    private final Set<Entity> entities = new LinkedHashSet<>();
    private final List<System> systems = new ArrayList<>();

    public Entity createEntity() {
        var entity = new Entity();
        entities.add(entity);
        return entity;
    }

    public boolean removeEntity(Entity entity) {
        return entities.remove(entity);
    }

    @SafeVarargs
    public final List<Entity> query(Class<? extends Component>... types) {
        for (var type : types) {
            Objects.requireNonNull(type, "type");
        }
        var matching = new ArrayList<Entity>();
        for (var entity : entities) {
            if (entity.hasAll(types)) {
                matching.add(entity);
            }
        }
        return List.copyOf(matching);
    }

    public void addSystem(System system) {
        systems.add(Objects.requireNonNull(system, "system"));
    }

    public boolean removeSystem(System system) {
        return systems.remove(system);
    }

    public void update(float delta) {
        for (var system : List.copyOf(systems)) {
            system.update(this, delta);
        }
    }
}
