package frontierstories.common.ecs;

import frontierstories.common.event.EventBus;

import java.util.List;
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

    public void dispose() {
        var systems = List.copyOf(registry.systems());
        registry.clear();
        RuntimeException failure = null;
        for (var system : systems.reversed()) {
            try {
                system.dispose();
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
