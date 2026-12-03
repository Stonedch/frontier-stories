package com.stonedch.frontierstories.ecs;

@FunctionalInterface
public interface System {
    void update(Iterable<Entity> entities, float delta);
}
