package com.stonedch.frontierstories.bootstrap;

import com.stonedch.frontierstories.ecs.World;
import com.stonedch.frontierstories.loader.Loader;
import com.stonedch.frontierstories.module.Module;
import com.stonedch.frontierstories.module.ModuleHandler;

import java.util.List;

public class Bootstrap implements AutoCloseable {
    private World world = new World();
    private ModuleHandler modules;

    public Bootstrap(List<? extends Module> modules) {
        this.modules = Loader.loadModules(world, modules);
    }

    public void update(float delta) {
        world.update(delta);
    }

    @Override
    public void close() {
        try {
            modules.dispose();
        } finally {
            world.clear();
        }
    }
}
