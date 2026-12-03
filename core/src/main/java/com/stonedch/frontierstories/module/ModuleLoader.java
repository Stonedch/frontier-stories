package com.stonedch.frontierstories.module;

import com.stonedch.frontierstories.ecs.World;

import java.util.Objects;

public final class ModuleLoader {
    private final ModuleRegistry registry;

    public ModuleLoader() {
        this(ModuleRegistry.builtin());
    }

    public ModuleLoader(ModuleRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    public void load(World world) {
        Objects.requireNonNull(world, "world");
        for (var factory : registry.factories()) {
            factory.get().initialize(world);
        }
    }
}
