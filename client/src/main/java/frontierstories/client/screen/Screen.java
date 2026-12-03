package frontierstories.client.screen;

import com.badlogic.gdx.ScreenAdapter;
import frontierstories.client.presentation.PresentationPipeline;
import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.event.EventBus;
import frontierstories.common.simulation.SimulationPipeline;

public abstract class Screen extends ScreenAdapter {
    private EntityRegistry entityRegistry;
    private EventBus events;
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
            var events = new EventBus();
            var simulation = new SimulationPipeline(entityRegistry, events);
            var presentation = new PresentationPipeline(entityRegistry, events);
            registerSimulationSystems(simulation);
            registerPresentationSystems(presentation);
            this.entityRegistry = entityRegistry;
            this.events = events;
            this.simulation = simulation;
            this.presentation = presentation;
        }
    }

    @Override
    public void render(float delta) {
        simulation.update(delta);
        events.dispatch();
        presentation.update(delta);
    }

    @Override
    public void dispose() {
        events.clear();
        entityRegistry.clear();
        entityRegistry = null;
        events = null;
        simulation = null;
        presentation = null;
    }
}
