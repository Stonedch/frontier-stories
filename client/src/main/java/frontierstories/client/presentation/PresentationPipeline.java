package frontierstories.client.presentation;

import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.ecs.SystemPipeline;
import frontierstories.common.event.EventBus;

public class PresentationPipeline extends SystemPipeline<PresentationSystem> {
    public PresentationPipeline(EntityRegistry entityRegistry, EventBus events) {
        super(entityRegistry, events);
    }
}
