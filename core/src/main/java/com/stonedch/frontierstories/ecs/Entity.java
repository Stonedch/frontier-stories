package com.stonedch.frontierstories.ecs;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class Entity {
    private final Map<Class<? extends Component>, Component> components = new LinkedHashMap<>();

    Entity() {
    }

    public Entity add(Component component) {
        Objects.requireNonNull(component, "component");
        components.put(component.getClass(), component);
        return this;
    }

    public <T extends Component> T get(Class<T> type) {
        return type.cast(components.get(Objects.requireNonNull(type, "type")));
    }
}
