package com.stonedch.frontierstories.loader;

import com.stonedch.frontierstories.ecs.World;
import com.stonedch.frontierstories.module.Module;
import com.stonedch.frontierstories.module.ModuleHandler;

import java.util.List;
import java.util.Objects;

public class Loader {
    private Loader() {
    }

    public static ModuleHandler loadModules(World world, List<? extends Module> modules) {
        Objects.requireNonNull(world, "world");
        var ordered = List.copyOf(modules);
        int started = 0;

        try {
            for (var module : ordered) {
                if (module.isInitialized()) {
                    throw new IllegalStateException("Module is already initialized");
                }
                started++;
                module.initialize(world);
            }
        } catch (RuntimeException exception) {
            try {
                new ModuleHandler(ordered.subList(0, started)).dispose();
            } catch (RuntimeException cleanupFailure) {
                if (cleanupFailure != exception) {
                    exception.addSuppressed(cleanupFailure);
                }
            }
            throw exception;
        }

        return new ModuleHandler(ordered);
    }
}
