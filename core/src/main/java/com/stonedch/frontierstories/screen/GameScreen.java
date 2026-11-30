package com.stonedch.frontierstories.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.stonedch.frontierstories.audio.BackgroundMusic;
import com.stonedch.frontierstories.camera.CameraController;
import com.stonedch.frontierstories.camera.CameraInputAdapter;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.config.controls.ControlSettings.Action;
import com.stonedch.frontierstories.data.GameSession;
import com.stonedch.frontierstories.data.background.BackdropData;
import com.stonedch.frontierstories.ecs.Entity;
import com.stonedch.frontierstories.ecs.component.Position;
import com.stonedch.frontierstories.ecs.system.SpriteRenderSystem;
import com.stonedch.frontierstories.ecs.system.UnitNameRenderSystem;
import com.stonedch.frontierstories.render.background.SpaceBackdrop;
import com.stonedch.frontierstories.ui.components.GameBar;
import com.stonedch.frontierstories.ui.components.Hud;
import com.stonedch.frontierstories.ui.components.SquadBar;
import com.stonedch.frontierstories.ui.kit.UiStage;
import com.stonedch.frontierstories.ui.window.PauseMenu;

public final class GameScreen extends ScreenAdapter {
    private final OrthographicCamera screenCamera = new OrthographicCamera();
    private final ExtendViewport viewport;
    private final CameraController camera;
    private final InputMultiplexer input;
    private final SpaceBackdrop backdrop;
    private final GameSession session;
    private final SpriteRenderSystem sprites;
    private final UnitNameRenderSystem unitNames = new UnitNameRenderSystem();
    private final UiStage stage;
    private final SquadBar squadBar;
    private final SquadSelection selection;
    private final SquadOrders orders;
    private final Hud rightHud;
    private final PauseMenu pauseMenu;
    private final Vector2 pointer = new Vector2();
    private final Matrix4 squadProjection = new Matrix4();

    public GameScreen(AssetManager assets, BackdropData backdropData, GameSession session,
                      BackgroundMusic music, Runnable returnToMainMenu) {
        this.session = session;
        var settings = SettingsLoader.getInstance();
        viewport = new ExtendViewport(settings.display.viewportWidth, settings.display.viewportHeight, screenCamera);
        camera = new CameraController(settings.camera, settings.controls);
        screenCamera.setToOrtho(true, viewport.getMinWorldWidth(), viewport.getMinWorldHeight());
        backdrop = new SpaceBackdrop(assets, backdropData);
        try {
            sprites = new SpriteRenderSystem();
        } catch (RuntimeException exception) {
            backdrop.dispose();
            throw exception;
        }
        try {
            stage = new UiStage(settings.display.viewportWidth, settings.display.viewportHeight);
        } catch (RuntimeException exception) {
            sprites.dispose();
            backdrop.dispose();
            throw exception;
        }
        try {
            orders = new SquadOrders(session.squad(), viewport, camera);
        } catch (RuntimeException exception) {
            stage.dispose();
            sprites.dispose();
            backdrop.dispose();
            throw exception;
        }
        selection = new SquadSelection(session.squad());
        stage.addActor(selection);
        squadBar = new SquadBar(sprites, this::select);
        stage.addActor(squadBar);
        pauseMenu = new PauseMenu(returnToMainMenu);
        rightHud = new Hud(session, camera, viewport, music);
        stage.addActor(rightHud);
        stage.bindLanguage(rightHud::refreshLanguage);
        var gameBar = new GameBar(session.squad(), this::openPauseMenu);
        stage.addActor(gameBar);
        stage.bindLanguage(gameBar::refreshLanguage);
        input = new InputMultiplexer(stage, new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (isPaused()) {
                    return false;
                }
                if (keycode == Input.Keys.ESCAPE) {
                    if (!selection.cancel() && !orders.cancel()) {
                        openPauseMenu();
                    }
                    return true;
                }
                if (!isEditingText() && keycode != Input.Keys.UNKNOWN
                    && settings.controls.current().get(Action.TIME_PAUSE).contains(keycode)) {
                    session.clock().togglePause();
                    return true;
                }
                return false;
            }

            @Override
            public boolean scrolled(float amountX, float amountY) {
                return isPaused();
            }

            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                if (isPaused()) {
                    return true;
                }
                return pointer == 0 && handleWorldPress(screenX, screenY, button);
            }

            @Override
            public boolean touchDragged(int screenX, int screenY, int pointer) {
                return pointer == 0 && (selection.drag(screenX, screenY) || orders.drag(screenX, screenY));
            }

            @Override
            public boolean touchUp(int screenX, int screenY, int pointer, int button) {
                if (pointer != 0) {
                    return false;
                }
                if (button == Input.Buttons.LEFT) {
                    return selection.finish(Math.clamp(screenX, 0, Gdx.graphics.getWidth() - 1),
                        Math.clamp(screenY, 0, Gdx.graphics.getHeight() - 1), orders::toWorld);
                }
                return button == Input.Buttons.RIGHT && orders.finish(screenX, screenY);
            }

            @Override
            public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
                if (pointer != 0) {
                    return false;
                }
                return button == Input.Buttons.LEFT ? selection.cancel() : button == Input.Buttons.RIGHT && orders.cancel();
            }
        }, new CameraInputAdapter(camera));
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(input);
    }

    @Override
    public void resize(int width, int height) {
        if (width > 0 && height > 0) {
            viewport.update(width, height, true);
            stage.resize(width, height);
        }
    }

    @Override
    public void render(float delta) {
        viewport.apply();
        boolean paused = isPaused();
        var clock = session.clock();
        float simulationDelta = paused ? 0f : clock.advance(delta);
        if (simulationDelta > 0f) {
            session.world().update(simulationDelta);
        }
        var squad = session.squad();
        var members = squad.members();
        var selected = squad.selectedMembers();
        float width = viewport.getWorldWidth();
        float height = viewport.getWorldHeight();
        if (!paused) {
            camera.update(Gdx.input, delta, width, height, selected.isEmpty() ? members : selected, !isEditingText());
        }
        ScreenUtils.clear(0f, 0f, 0f, 1f);
        backdrop.draw(screenCamera.combined, width, height, camera.x(), camera.y(), camera.zoom(), clock.elapsedSeconds());
        squadProjection.setToOrtho2D(0f, 0f, width, height)
            .translate(width / 2f, height / 2f, 0f)
            .scale(camera.zoom(), camera.zoom(), 1f)
            .translate(-camera.x(), camera.y(), 0f);
        orders.draw(squadProjection);
        sprites.render(members, squadProjection);
        unitNames.render(stage.getBatch(), selected, squadProjection);
        squadBar.refresh(members, selected, stage.getWidth() - rightHud.reservedWidth());
        rightHud.refresh(paused);
        stage.act(delta);
        stage.draw();
    }

    private boolean isPaused() {
        return pauseMenu.getStage() != null;
    }

    private boolean isEditingText() {
        return stage.getKeyboardFocus() instanceof TextField;
    }

    private void openPauseMenu() {
        cancelWorldInput();
        pauseMenu.open(stage);
    }

    private void select(Entity member, boolean center) {
        var squad = session.squad();
        if (center) {
            if (!squad.selectedMembers().contains(member)) {
                squad.select(member);
            }
            var position = member.get(Position.class);
            if (position != null && squad.selectedMembers().contains(member)) {
                camera.centerOn(position);
            }
        } else if (shiftPressed()) {
            squad.toggle(member);
        } else {
            squad.select(member);
        }
    }

    private static boolean shiftPressed() {
        return Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);
    }

    private boolean handleWorldPress(int screenX, int screenY, int button) {
        if (button != Input.Buttons.LEFT && button != Input.Buttons.RIGHT) {
            return false;
        }
        stage.screenToStageCoordinates(pointer.set(screenX, screenY));
        var hovered = stage.hit(pointer.x, pointer.y, true);
        if (hovered != null && hovered != stage.getRoot()) {
            return false;
        }
        if (isEditingText()) {
            stage.setKeyboardFocus(null);
        }
        if (selection.isActive() || orders.isActive()) {
            return true;
        }
        if (button == Input.Buttons.RIGHT) {
            return orders.begin(screenX, screenY);
        }
        selection.begin(screenX, screenY, shiftPressed());
        return true;
    }

    @Override
    public void pause() {
        cancelWorldInput();
    }

    private void cancelWorldInput() {
        stage.cancelTouchFocus();
        selection.cancel();
        orders.cancel();
    }

    @Override
    public void hide() {
        selection.cancel();
        orders.cancel();
        if (Gdx.input.getInputProcessor() == input) {
            Gdx.input.setInputProcessor(null);
        }
    }

    @Override
    public void dispose() {
        orders.dispose();
        stage.dispose();
        sprites.dispose();
        backdrop.dispose();
    }
}
