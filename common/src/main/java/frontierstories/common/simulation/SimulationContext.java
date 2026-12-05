package frontierstories.common.simulation;

import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.event.EventBus;

import java.util.Objects;

public record SimulationContext(EntityRegistry entityRegistry, EventBus events) {
    public SimulationContext {
        Objects.requireNonNull(entityRegistry, "entityRegistry");
        Objects.requireNonNull(events, "events");
    }
}
