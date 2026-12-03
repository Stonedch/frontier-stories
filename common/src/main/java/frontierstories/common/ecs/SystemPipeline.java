package frontierstories.common.ecs;

import frontierstories.common.event.EventBus;

import java.util.Objects;

public abstract class SystemPipeline<S extends System> {
    private EntityRegistry entityRegistry;
    private EventBus events;
    private SystemRegistry<S> registry = new SystemRegistry<>();

    protected SystemPipeline(EntityRegistry entityRegistry, EventBus events) {
        this.entityRegistry = Objects.requireNonNull(entityRegistry, "entityRegistry");
        this.events = Objects.requireNonNull(events, "events");
    }

    public EventBus events() {
        return events;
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
