package frontierstories.common.simulation;

import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.ecs.SystemPipeline;
import frontierstories.common.event.EventBus;

public class SimulationPipeline extends SystemPipeline<SimulationSystem> {
    public SimulationPipeline(EntityRegistry entityRegistry, EventBus events) {
        super(entityRegistry, events);
    }
}
