package frontierstories.client.presentation;

import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.ecs.SystemPipeline;

public class PresentationPipeline extends SystemPipeline<PresentationSystem> {
    public PresentationPipeline(EntityRegistry entityRegistry) {
        super(entityRegistry);
    }
}
