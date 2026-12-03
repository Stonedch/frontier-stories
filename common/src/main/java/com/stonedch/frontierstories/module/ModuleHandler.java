package com.stonedch.frontierstories.module;

import java.util.List;

public class ModuleHandler {
    private List<Module> modules;

    public ModuleHandler(List<? extends Module> modules) {
        this.modules = List.copyOf(modules);
    }

    public List<Module> modules() {
        return modules;
    }

    public void dispose() {
        var loaded = modules;
        modules = List.of();
        RuntimeException failure = null;
        for (int i = loaded.size() - 1; i >= 0; i--) {
            try {
                loaded.get(i).dispose();
            } catch (RuntimeException exception) {
                if (failure == null) {
                    failure = exception;
                } else if (failure != exception) {
                    failure.addSuppressed(exception);
                }
            }
        }
        if (failure != null) {
            throw failure;
        }
    }
}
