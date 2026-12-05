package frontierstories.common.simulation;

import frontierstories.common.ecs.SystemPipeline;

public class SimulationPipeline extends SystemPipeline<SimulationSystem> {
    public SimulationPipeline(SimulationContext context) {
        super(context.entityRegistry(), context.events());
    }
}
