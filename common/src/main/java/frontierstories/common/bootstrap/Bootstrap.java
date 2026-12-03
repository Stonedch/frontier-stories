package frontierstories.common.bootstrap;

import frontierstories.common.ecs.World;
import frontierstories.common.loader.Loader;
import frontierstories.common.module.Module;
import frontierstories.common.module.ModuleHandler;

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
