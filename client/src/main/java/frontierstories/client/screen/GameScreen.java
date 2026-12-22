package frontierstories.client.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import frontierstories.client.audio.AudioService;
import frontierstories.client.config.PostProcessingSettings;
import frontierstories.client.config.SessionSettings;
import frontierstories.client.input.DeveloperInput;
import frontierstories.client.input.InputAction;
import frontierstories.client.input.InputActions;
import frontierstories.client.input.InputService;
import frontierstories.client.input.SquadInput;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.presentation.PostProcessor;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.PresentationPipeline;
import frontierstories.client.presentation.systems.LightingSystem;
import frontierstories.client.presentation.systems.ShadowRenderSystem;
import frontierstories.client.presentation.systems.TileRenderSystem;
import frontierstories.client.presentation.systems.WorldBarrierSystem;
import frontierstories.client.presentation.systems.background.SpaceBackdropSystem;
import frontierstories.client.presentation.systems.background.render.SpaceBackdrop;
import frontierstories.client.presentation.systems.camera.CameraControlSystem;
import frontierstories.client.presentation.systems.movement.RouteRenderSystem;
import frontierstories.client.presentation.systems.sprites.BodySpriteSystem;
import frontierstories.client.presentation.systems.sprites.SpriteRenderSystem;
import frontierstories.client.presentation.systems.sprites.SpriteRegistry;
import frontierstories.client.presentation.systems.time.GameTimeSystem;
import frontierstories.client.ui.components.CameraCoordinates;
import frontierstories.client.ui.components.DeveloperOverlay;
import frontierstories.client.ui.components.FpsDisplay;
import frontierstories.client.ui.components.GameBar;
import frontierstories.client.ui.components.NeedsPanel;
import frontierstories.client.ui.components.SelectionOverlay;
import frontierstories.client.ui.components.SquadBar;
import frontierstories.client.ui.components.SquadTabs;
import frontierstories.client.ui.components.WorkToggle;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.window.DeveloperWindow;
import frontierstories.client.ui.window.EntityEditorWindow;
import frontierstories.client.ui.window.PauseMenu;
import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.event.EventBus;
import frontierstories.common.prototypes.PrototypeRegistry;
import frontierstories.common.simulation.GameClock;
import frontierstories.common.simulation.GameState;
import frontierstories.client.ui.window.SaveWindow;
import java.util.function.Consumer;
import com.badlogic.gdx.graphics.OrthographicCamera;
import frontierstories.common.simulation.InventorySystem;
import frontierstories.common.simulation.SquadRoster;

import java.util.UUID;

public abstract class GameScreen extends Screen {
    private final EventBus events = new EventBus();

    private final PostProcessingSettings effects = new PostProcessingSettings();

    private final PostProcessor postProcessor = new PostProcessor(effects);

    private final GameClock clock;

    private final EntityRegistry entityRegistry;

    private final GameState state;

    private final Consumer<GameState> loadGame;

    private final InventorySystem inventory;

    private final InputService input;

    private final InputMultiplexer processors = new InputMultiplexer();

    private InputProcessor previousInput;

    private final AudioService audioService;

    private final SessionSettings session;

    private final Runnable returnToMenu;

    private final SpaceBackdrop backdrop;

    private final SpriteRegistry sprites;

    private final PrototypeRegistry prototypes;

    protected DeveloperInput developer;

    private BodySpriteSystem bodies;

    private final UUID localPlayerId;

    protected final SquadRoster roster;

    private SquadInput squadInput;

    private CameraControlSystem cameraControls;

    private GameBar bar;

    private UiStage stage;

    private PauseMenu pauseMenu;

    private SaveWindow.Actions saves;

    private PresentationPipeline presentation;

    protected GameScreen(SessionSettings session, AudioService audioService, GameState state, Runnable returnToMenu,
                         SpaceBackdrop backdrop, SpriteRegistry sprites, Consumer<GameState> loadGame, PrototypeRegistry prototypes) {
        this.prototypes = prototypes;
        this.session = session;
        input = new InputService(session.controls());
        this.state = state;
        this.loadGame = loadGame;
        entityRegistry = state.entities;
        inventory = new InventorySystem(entityRegistry);
        roster = state.roster;
        localPlayerId = roster.playerId();
        if (state.initialView != null) {
            var camera = (OrthographicCamera) viewport().getCamera();
            camera.position.set(state.initialView.x(), state.initialView.y(), 0);
            camera.zoom = state.initialView.zoom();
            camera.update();
        }
        this.returnToMenu = returnToMenu;
        this.backdrop = backdrop;
        this.sprites = sprites;
        this.clock = state.clock;
        this.audioService = audioService;
    }

    private void handleMenuKey() {
        if (stage.closeTopModal()) return;
        if (developer != null && developer.cancel()) return;
        if (squadInput == null || !squadInput.cancel()) openMenu();
    }

    protected void openMenu() { pauseMenu.open(); }

    private PauseMenu createPauseMenu() {
        saves = new SaveWindow.Actions(stage, loadGame, file -> {
            var camera = (OrthographicCamera) viewport().getCamera();
            state.save(file, new GameState.View(camera.position.x, camera.position.y, camera.zoom));
        });
        return new PauseMenu(stage, returnToMenu, saves);
    }

    protected void registerOptionalAction(InputAction action) {
        input.register(action, session.controls().bindings(action));
    }

    protected UUID localPlayerId() {
        return localPlayerId;
    }

    protected GameClock clock() {
        return clock;
    }

    protected void updateGame(InputService input, float delta) {
    }

    protected EntityRegistry entityRegistry() {
        return entityRegistry;
    }

    protected EventBus events() {
        return events;
    }

    private void registerPresentationSystems(PresentationPipeline presentation, PresentationContext context) {
        cameraControls = new CameraControlSystem(context, state.initialView != null);
        presentation.addSystem(cameraControls);
        presentation.addSystem(new SpaceBackdropSystem(context, backdrop));
        var lighting = new LightingSystem(context, state.tiles, sprites, effects);
        presentation.addSystem(lighting);
        presentation.addSystem(new TileRenderSystem(context, state.tiles, sprites, lighting));
        bodies = new BodySpriteSystem(context, sprites);
        presentation.addSystem(bodies);
        presentation.addSystem(new ShadowRenderSystem(context, lighting, effects.contactIntensity));
        setupWorld(context, presentation, lighting);
        presentation.addSystem(new WorldBarrierSystem(context));
    }

    protected void setupWorld(PresentationContext context, PresentationPipeline presentation, LightingSystem lighting) {
        pauseMenu = createPauseMenu();
        var selection = new SquadSelection(roster, sprites);
        squadInput = new SquadInput(context, localPlayerId, selection);
        presentation.addSystem(new RouteRenderSystem(context, selection.members(), squadInput, state.tiles));
        presentation.addSystem(new SpriteRenderSystem(context, sprites, lighting));
        var time = new GameTimeSystem(context, clock);
        presentation.addSystem(time);
        buildHud(context, selection, time);
        stage.onRebuild(() -> {
            input.apply(session.controls());
            if (developer != null) {
                processors.removeProcessor(developer);
                developer.cancel();
                developer = null;
            }
            squadInput.cancel();
            pauseMenu = createPauseMenu();
            time.rebuild();
            buildHud(context, selection, time);
            if (developer != null) processors.addProcessor(processors.getProcessors().indexOf(squadInput, true), developer);
            if (stage.wasOpen(PauseMenu.class)) pauseMenu.open();
            pauseMenu.openSettings();
        });
    }

    private void buildHud(PresentationContext context, SquadSelection selection, GameTimeSystem time) {
        var hud = new Table();
        hud.setFillParent(true);
        hud.setTouchable(Touchable.childrenOnly);
        hud.bottom();
        var squad = new SquadBar(stage.theme(), sprites, cameraControls, input, selection);
        var left = new Table();
        left.setTouchable(Touchable.childrenOnly);
        left.add(new SquadTabs(stage.theme(), selection)).minWidth(0).growX().padBottom(6).row();
        left.add(squad).grow();
        hud.add(left).grow().pad(12, 12, 6, 6);
        var right = new Table();
        right.setTouchable(Touchable.childrenOnly);
        right.add(new CameraCoordinates(stage.theme(), viewport().getCamera())).right().padTop(12).row();
        var fps = new FpsDisplay(stage.theme());
        fps.setVisible(stage.settings().showFps());
        right.add(fps).right().row();
        var controls = new Table();
        controls.add(new WorkToggle(stage.theme(), selection)).fillY().spaceRight(6);
        controls.add(time.panel()).fillY();
        right.add(new NeedsPanel(stage.theme(), selection, NeedsPanel.View.ALERTS)).expand().bottom().right().padBottom(6).row();
        right.add(controls).right().padBottom(6);
        hud.add(right).fillY().padRight(12).row();
        var developerWindow = session.general().developerMode() ? createDeveloper(context) : null;
        bar = new GameBar(stage, state, prototypes, selection, inventory, sprites, squadInput, order -> {
            if (developer != null) developer.cancel();
            squadInput.startAreaOrder(order);
        }, developerWindow == null ? null : developerWindow::open, pauseMenu::open);
        left.row();
        left.add(bar.panels()).left();
        hud.add(bar).colspan(2).growX();
        stage.addActor(new SelectionOverlay(context, squadInput, selection, sprites));
        stage.addActor(new DeveloperOverlay(context, sprites, () -> developer));
        stage.addActor(hud);
        bar.restoreWindows(stage);
        if (developerWindow != null) developerWindow.restoreWindows();
        stage.onSettingsChanged(() -> {
            input.apply(session.controls());
            if (!clock.speeds().equals(session.developer().speeds())) time.rebuild();
            fps.setVisible(stage.settings().showFps());
            if (session.general().developerMode() == (developer != null)) return;
            if (developer == null) {
                var window = createDeveloper(context);
                processors.addProcessor(processors.getProcessors().indexOf(squadInput, true), developer);
                bar.setDeveloper(stage, window::open);
            } else {
                developer.cancel();
                processors.removeProcessor(developer);
                developer = null;
                DeveloperWindow.closeAll(stage);
                bar.setDeveloper(stage, null);
            }
        });
    }

    private DeveloperWindow createDeveloper(PresentationContext context) {
        developer = new DeveloperInput(context, prototypes, sprites, state.tiles, bodies);
        var editor = new EntityEditorWindow(stage, entityRegistry, prototypes, sprites, roster);
        return new DeveloperWindow(stage, developer, editor::edit, pauseMenu::openDeveloperSettings);
    }

    @Override
    public void show() {
        if (stage == null) {
            stage = new UiStage(session);
        }
        if (presentation == null) {
            try {
                var context = new PresentationContext(entityRegistry, events, viewport(), audioService, input, stage);
                presentation = new PresentationPipeline(context);
                registerPresentationSystems(presentation, context);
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
        if (Gdx.input.getInputProcessor() != processors) {
            previousInput = Gdx.input.getInputProcessor();
            processors.clear();
            processors.addProcessor(stage.bindingCapture());
            processors.addProcessor(new InputAdapter() {
                @Override
                public boolean keyDown(int keycode) {
                    if (!stage.isMenuKey(keycode)) return false;
                    handleMenuKey();
                    return true;
                }
            });
            if (previousInput != null) {
                processors.addProcessor(previousInput);
            }
            processors.addProcessor(stage);
            if (developer != null) processors.addProcessor(developer);
            if (squadInput != null) processors.addProcessor(squadInput);
            processors.addProcessor(input);
            Gdx.input.setInputProcessor(processors);
        }
    }

    @Override
    public void resize(int width, int height) {
        super.resize(width, height);
        if (stage != null && width > 0 && height > 0) {
            stage.resize(width, height);
        }
    }

    @Override
    public void render(float delta) {
        input.beginFrame(Gdx.input);
        try {
            updateGame(input, delta);
            events.dispatch();
            if (bar != null && !stage.hasModal()) {
                if (input.isJustPressed(InputActions.ARCHITECT)) bar.toggleArchitect();
                else if (input.isJustPressed(InputActions.STATS)) bar.toggleStats();
                else if (input.isJustPressed(InputActions.INVENTORY)) bar.toggleInventory();
            }
            if (saves != null && input.isJustPressed(InputActions.QUICK_SAVE)) saves.quickSave();
            else if (saves != null && input.isJustPressed(InputActions.QUICK_LOAD)) saves.quickLoad();
            super.render(delta);
            postProcessor.render(presentation, delta, clock.elapsedSeconds());
            drawStage(stage, delta);
        } finally {
            input.endFrame();
        }
    }

    @Override
    public void pause() {
        if (developer != null) developer.cancel();
        if (squadInput != null) squadInput.cancel();
        input.reset();
    }

    @Override
    public void hide() {
        detachInput();
    }

    private void detachInput() {
        if (developer != null) developer.cancel();
        if (squadInput != null) squadInput.cancel();
        if (Gdx.input.getInputProcessor() == processors) {
            Gdx.input.setInputProcessor(previousInput);
        }
        processors.clear();
        previousInput = null;
        input.reset();
    }

    @Override
    public void dispose() {
        detachInput();
        try {
            if (presentation != null) {
                presentation.dispose();
            }
        } finally {
            presentation = null;
            postProcessor.dispose();
            squadInput = null;
            developer = null;
            if (stage != null) {
                pauseMenu = null;
                saves = null;
                stage.dispose();
                stage = null;
            }
            entityRegistry.clear();
            events.clear();
            super.dispose();
        }
    }
}
