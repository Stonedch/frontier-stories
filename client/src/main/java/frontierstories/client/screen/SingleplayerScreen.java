package frontierstories.client.screen;

import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.PresentationPipeline;
import frontierstories.client.presentation.systems.background.SpaceBackdropSystem;
import frontierstories.common.simulation.SimulationPipeline;

public class SingleplayerScreen extends GameScreen {
    private SimulationPipeline simulation;

    protected void registerSimulationSystems(SimulationPipeline simulation) {
    }

    @Override
    protected void registerPresentationSystems(PresentationPipeline presentation) {
        var context = new PresentationContext(viewport());
        presentation.addSystem(new SpaceBackdropSystem(context));
    }

    @Override
    public void show() {
        super.show();
        if (simulation == null) {
            var simulation = new SimulationPipeline(entityRegistry(), events());
            registerSimulationSystems(simulation);
            this.simulation = simulation;
        }
    }

    @Override
    public void render(float delta) {
        simulation.update(delta);
        super.render(delta);
    }

    @Override
    public void dispose() {
        try {
            if (simulation != null) {
                simulation.dispose();
            }
        } finally {
            simulation = null;
            super.dispose();
        }
    }
}
