package frontierstories.client.presentation;

import com.badlogic.gdx.utils.viewport.Viewport;
import frontierstories.client.audio.AudioService;
import frontierstories.common.ecs.SystemPipeline;

public class PresentationPipeline extends SystemPipeline<PresentationSystem> {
    private final AudioService audioService;
    private final Viewport viewport;

    public PresentationPipeline(PresentationContext context) {
        super(context.entityRegistry(), context.events());
        audioService = context.audioService();
        viewport = context.viewport();
    }
}
