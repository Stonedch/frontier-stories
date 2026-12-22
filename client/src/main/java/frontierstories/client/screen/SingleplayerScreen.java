package frontierstories.client.screen;

import frontierstories.client.audio.AudioService;
import frontierstories.client.config.SessionSettings;
import frontierstories.client.input.InputAction;
import frontierstories.client.input.InputActions;
import frontierstories.client.input.InputService;
import frontierstories.client.presentation.systems.background.render.SpaceBackdrop;
import frontierstories.client.presentation.systems.sprites.SpriteRegistry;
import frontierstories.common.prototypes.PrototypeRegistry;
import frontierstories.common.simulation.NeedsSystem;
import frontierstories.common.simulation.GameState;
import frontierstories.common.simulation.MiningSystem;
import frontierstories.common.simulation.MovementSystem;
import frontierstories.common.simulation.RestSystem;

import frontierstories.common.simulation.SimulationContext;
import frontierstories.common.simulation.SimulationPipeline;

import java.util.List;
import java.util.function.Consumer;

public class SingleplayerScreen extends GameScreen {
    private final SimulationContext simulationContext;

    private final List<Float> boundSpeeds = clock().speeds();

    private final List<InputAction> speedActions = boundSpeeds.stream().map(InputActions::timeSpeed).toList();

    private SimulationPipeline simulation;

    public SingleplayerScreen(SessionSettings session, AudioService audioService, Runnable returnToMenu,
                              SpaceBackdrop backdrop, SpriteRegistry sprites, PrototypeRegistry prototypes,
                              GameState state, Consumer<GameState> loadGame) {
        super(session, audioService, state, returnToMenu, backdrop, sprites, loadGame, prototypes);
        prototypes.resolveRandomItems(entityRegistry());
        simulationContext = new SimulationContext(entityRegistry(), events(), clock(), prototypes, state.tiles);
        speedActions.forEach(this::registerOptionalAction);
    }

    protected void registerSimulationSystems(SimulationPipeline simulation, SimulationContext context) {
        simulation.addSystem(new NeedsSystem());
        simulation.addSystem(new MovementSystem(context));
        simulation.addSystem(new MiningSystem(context));
        simulation.addSystem(new RestSystem(context.tiles()));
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
    protected void updateGame(InputService input, float delta) {
        if (input.isJustPressed(InputActions.TIME_PAUSE)) clock().togglePause();
        for (int i = 0; i < speedActions.size(); i++) {
            float speed = boundSpeeds.get(i);
            if (input.isJustPressed(speedActions.get(i)) && clock().speeds().contains(speed)) clock().setSpeed(speed);
        }
        float simulationDelta = clock().advance(delta);
        if (simulationDelta > 0f) simulation.update(simulationDelta);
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
