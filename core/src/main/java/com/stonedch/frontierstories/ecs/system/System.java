package com.stonedch.frontierstories.ecs.system;

import com.stonedch.frontierstories.ecs.World;

@FunctionalInterface
public interface System {
    void update(World world, float delta);
}
