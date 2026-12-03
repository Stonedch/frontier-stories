package com.stonedch.frontierstories.module;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

public final class ModuleRegistry {
    private final List<Supplier<? extends Module>> factories = new ArrayList<>();

    public static ModuleRegistry builtin() {
        var registry = new ModuleRegistry();
        return registry;
    }

    public void register(Supplier<? extends Module> factory) {
        factories.add(Objects.requireNonNull(factory, "factory"));
    }

    List<Supplier<? extends Module>> factories() {
        return List.copyOf(factories);
    }
}
