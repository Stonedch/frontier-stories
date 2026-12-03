package frontierstories.common.simulation;

import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.ecs.SystemPipeline;

public class SimulationPipeline extends SystemPipeline<SimulationSystem> {
    public SimulationPipeline(EntityRegistry entityRegistry) {
        super(entityRegistry);
    }
}
