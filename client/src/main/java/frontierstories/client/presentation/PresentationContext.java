package frontierstories.client.presentation;

import com.badlogic.gdx.utils.viewport.Viewport;
import frontierstories.client.audio.AudioService;
import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.event.EventBus;

import java.util.Objects;

public record PresentationContext(EntityRegistry entityRegistry, EventBus events,
                                  Viewport viewport, AudioService audioService) {
    public PresentationContext {
        Objects.requireNonNull(entityRegistry, "entityRegistry");
        Objects.requireNonNull(events, "events");
        Objects.requireNonNull(viewport, "viewport");
        Objects.requireNonNull(audioService, "audioService");
    }
}
