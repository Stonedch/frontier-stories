package com.stonedch.frontierstories.module;

import com.stonedch.frontierstories.ecs.World;

import java.util.Objects;

public abstract class Module {
    private World world;

    public final void initialize(World world) {
        if (this.world != null) {
            throw new IllegalStateException("Module is already initialized");
        }
        Objects.requireNonNull(world, "world");
        onInitialize(world);
        this.world = world;
    }

    protected void onInitialize(World world) {
    }

    protected final World world() {
        requireInitialized();
        return world;
    }

    protected final void requireInitialized() {
        if (world == null) {
            throw new IllegalStateException("Module must be initialized before use");
        }
    }
}
