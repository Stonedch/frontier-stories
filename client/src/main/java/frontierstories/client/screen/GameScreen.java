package frontierstories.client.screen;

import frontierstories.client.presentation.PresentationPipeline;
import frontierstories.common.ecs.EntityRegistry;

public abstract class GameScreen extends Screen {
    private EntityRegistry entityRegistry;
    private PresentationPipeline presentation;

    protected EntityRegistry entityRegistry() {
        return entityRegistry;
    }

    protected abstract void registerPresentationSystems(PresentationPipeline presentation);

    @Override
    public void show() {
        if (entityRegistry == null) {
            var entityRegistry = new EntityRegistry();
            var presentation = new PresentationPipeline(entityRegistry, events());
            registerPresentationSystems(presentation);
            this.entityRegistry = entityRegistry;
            this.presentation = presentation;
        }
    }

    @Override
    public void render(float delta) {
        super.render(delta);
        presentation.update(delta);
    }

    @Override
    public void dispose() {
        super.dispose();
        entityRegistry.clear();
        entityRegistry = null;
        presentation = null;
    }
}
