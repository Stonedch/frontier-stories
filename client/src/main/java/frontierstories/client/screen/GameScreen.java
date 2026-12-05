package frontierstories.client.screen;

import frontierstories.client.audio.AudioService;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.PresentationPipeline;
import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.event.EventBus;

public abstract class GameScreen extends Screen {
    private final EventBus events = new EventBus();
    private final EntityRegistry entityRegistry = new EntityRegistry();
    private final PresentationContext presentationContext;
    private PresentationPipeline presentation;

    protected GameScreen(AudioService audioService) {
        presentationContext = new PresentationContext(entityRegistry, events, viewport(), audioService);
    }

    protected EntityRegistry entityRegistry() {
        return entityRegistry;
    }

    protected EventBus events() {
        return events;
    }

    protected abstract void registerPresentationSystems(PresentationPipeline presentation, PresentationContext context);

    @Override
    public void show() {
        if (presentation == null) {
            presentation = new PresentationPipeline(presentationContext);
            try {
                registerPresentationSystems(presentation, presentationContext);
            } catch (RuntimeException exception) {
                try {
                    dispose();
                } catch (RuntimeException cleanupFailure) {
                    if (cleanupFailure != exception) {
                        exception.addSuppressed(cleanupFailure);
                    }
                }
                throw exception;
            }
        }
    }

    @Override
    public void render(float delta) {
        events.dispatch();
        super.render(delta);
        presentation.update(delta);
    }

    @Override
    public void dispose() {
        try {
            if (presentation != null) {
                presentation.dispose();
            }
        } finally {
            presentation = null;
            entityRegistry.clear();
            events.clear();
            super.dispose();
        }
    }
}
