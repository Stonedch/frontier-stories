package frontierstories.common.ecs;

import java.util.Objects;

public abstract class SystemPipeline<S extends System> {
    private EntityRegistry entityRegistry;
    private SystemRegistry<S> registry = new SystemRegistry<>();

    protected SystemPipeline(EntityRegistry entityRegistry) {
        this.entityRegistry = Objects.requireNonNull(entityRegistry, "entityRegistry");
    }

    public void addSystem(S system) {
        registry.addSystem(system);
    }

    public void update(float delta) {
        var entities = entityRegistry.entities();
        var systems = registry.systems();
        for (int i = 0, count = systems.size(); i < count; i++) {
            systems.get(i).update(entities, delta);
        }
    }
}
