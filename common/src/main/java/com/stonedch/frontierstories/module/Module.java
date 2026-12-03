package com.stonedch.frontierstories.module;

import com.stonedch.frontierstories.ecs.World;

import java.util.Objects;

public abstract class Module {
    private boolean initialized;

    public final void initialize(World world) {
        if (isInitialized()) {
            throw new IllegalStateException("Module is already initialized");
        }
        Objects.requireNonNull(world, "world");
        onInitialize(world);
        initialized = true;
    }

    public final boolean isInitialized() {
        return initialized;
    }

    protected void onInitialize(World world) {
    }

    public abstract void dispose();
}
