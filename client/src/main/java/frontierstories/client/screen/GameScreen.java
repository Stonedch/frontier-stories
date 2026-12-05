package frontierstories.client.screen;

import com.badlogic.gdx.utils.ScreenUtils;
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
        ScreenUtils.clear(0f, 0f, 0f, 1f);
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
            if (entityRegistry != null) {
                entityRegistry.clear();
                entityRegistry = null;
            }
            super.dispose();
        }
    }
}
