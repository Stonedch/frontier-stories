package frontierstories.client.screen;

import com.badlogic.gdx.utils.ScreenUtils;
import frontierstories.client.presentation.PresentationPipeline;
import frontierstories.common.simulation.SimulationPipeline;

public class SingleplayerScreen extends GameScreen {
    private SimulationPipeline simulation;

    protected void registerSimulationSystems(SimulationPipeline simulation) {
    }

    @Override
    protected void registerPresentationSystems(PresentationPipeline presentation) {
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
        ScreenUtils.clear(0f, 0f, 0f, 1f);
        super.render(delta);
    }

    @Override
    public void dispose() {
        simulation = null;
        super.dispose();
    }
}
