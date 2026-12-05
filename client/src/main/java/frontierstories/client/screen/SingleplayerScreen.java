package frontierstories.client.screen;

import frontierstories.client.audio.AudioService;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.PresentationPipeline;
import frontierstories.client.presentation.systems.background.SpaceBackdropSystem;
import frontierstories.common.simulation.SimulationContext;
import frontierstories.common.simulation.SimulationPipeline;

public class SingleplayerScreen extends GameScreen {
    private final SimulationContext simulationContext;
    private SimulationPipeline simulation;

    public SingleplayerScreen(AudioService audioService) {
        super(audioService);
        simulationContext = new SimulationContext(entityRegistry(), events());
    }

    protected void registerSimulationSystems(SimulationPipeline simulation, SimulationContext context) {
    }

    @Override
    protected void registerPresentationSystems(PresentationPipeline presentation, PresentationContext context) {
        presentation.addSystem(new SpaceBackdropSystem(context));
    }

    @Override
    public void show() {
        super.show();
        if (simulation == null) {
            simulation = new SimulationPipeline(simulationContext);
            try {
                registerSimulationSystems(simulation, simulationContext);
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
