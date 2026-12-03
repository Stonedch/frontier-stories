package frontierstories.client.screen;

import com.badlogic.gdx.ScreenAdapter;
import frontierstories.client.presentation.PresentationPipeline;
import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.simulation.SimulationPipeline;

public abstract class Screen extends ScreenAdapter {
    private EntityRegistry entityRegistry;
    private SimulationPipeline simulation;
    private PresentationPipeline presentation;

    protected void registerSimulationSystems(SimulationPipeline simulation) {
    }

    protected void registerPresentationSystems(PresentationPipeline presentation) {
    }

    @Override
    public void show() {
        if (entityRegistry == null) {
            var entityRegistry = new EntityRegistry();
            var simulation = new SimulationPipeline(entityRegistry);
            var presentation = new PresentationPipeline(entityRegistry);
            registerSimulationSystems(simulation);
            registerPresentationSystems(presentation);
            this.entityRegistry = entityRegistry;
            this.simulation = simulation;
            this.presentation = presentation;
        }
    }

    @Override
    public void render(float delta) {
        if (entityRegistry != null) {
            simulation.update(delta);
            presentation.update(delta);
        }
    }

    @Override
    public void dispose() {
        if (entityRegistry != null) {
            entityRegistry.clear();
            entityRegistry = null;
            simulation = null;
            presentation = null;
        }
    }
}
