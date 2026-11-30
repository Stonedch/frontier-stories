package com.stonedch.frontierstories.ecs;

import com.stonedch.frontierstories.ecs.component.Component;
import com.stonedch.frontierstories.ecs.system.System;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

public final class World {
    private final Set<Entity> entities = new LinkedHashSet<>();
    private final List<System> systems = new ArrayList<>();
    private final List<Consumer<Entity>> entityRemovalListeners = new ArrayList<>();

    public Entity createEntity() {
        var entity = new Entity();
        entities.add(entity);
        return entity;
    }

    public boolean removeEntity(Entity entity) {
        if (!entities.remove(entity)) {
            return false;
        }
        for (var listener : List.copyOf(entityRemovalListeners)) {
            listener.accept(entity);
        }
        return true;
    }

    public boolean contains(Entity entity) {
        return entities.contains(entity);
    }

    public void onEntityRemoved(Consumer<Entity> listener) {
        entityRemovalListeners.add(Objects.requireNonNull(listener, "listener"));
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
