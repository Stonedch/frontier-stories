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
import com.stonedch.frontierstories.render.background.SpaceBackdrop;
import com.stonedch.frontierstories.ui.components.GameTimeHud;
import com.stonedch.frontierstories.ui.components.MusicPlayer;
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
    private final UiStage hud;
    private final SquadBar squadBar;
    private final SquadOrders orders;
    private final GameTimeHud gameTimeHud;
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
            hud = new UiStage(settings.display.viewportWidth, settings.display.viewportHeight);
        } catch (RuntimeException exception) {
            sprites.dispose();
            backdrop.dispose();
            throw exception;
        }
        try {
            orders = new SquadOrders(session.squad(), viewport, camera);
        } catch (RuntimeException exception) {
            hud.dispose();
            sprites.dispose();
            backdrop.dispose();
            throw exception;
        }
        squadBar = new SquadBar(sprites, this::select);
        hud.addActor(squadBar);
        gameTimeHud = new GameTimeHud(session.clock());
        hud.addActor(gameTimeHud);
        if (music != null) {
            var player = new MusicPlayer(music);
            gameTimeHud.addMusicPlayer(player);
            hud.bindLanguage(player::refreshLanguage);
        }
        pauseMenu = new PauseMenu(returnToMainMenu);
        input = new InputMultiplexer(hud, new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (isPaused()) {
                    return false;
                }
                if (keycode == Input.Keys.ESCAPE) {
                    if (!orders.cancel()) {
                        pauseMenu.open(hud);
                    }
                    return true;
                }
                if (keycode != Input.Keys.UNKNOWN && settings.controls.current().get(Action.TIME_PAUSE).contains(keycode)) {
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
                return pointer == 0 && handleWorldClick(screenX, screenY, button);
            }

            @Override
            public boolean touchDragged(int screenX, int screenY, int pointer) {
                return pointer == 0 && orders.drag(screenX, screenY);
            }

            @Override
            public boolean touchUp(int screenX, int screenY, int pointer, int button) {
                return pointer == 0 && button == Input.Buttons.RIGHT && orders.finish(screenX, screenY);
            }

            @Override
            public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
                return pointer == 0 && button == Input.Buttons.RIGHT && orders.cancel();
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
            hud.resize(width, height);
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
            camera.update(Gdx.input, delta, width, height, selected.isEmpty() ? members : selected);
        }
        ScreenUtils.clear(0f, 0f, 0f, 1f);
        backdrop.draw(screenCamera.combined, width, height, camera.x(), camera.y(), camera.zoom(), clock.elapsedSeconds());
        squadProjection.setToOrtho2D(0f, 0f, width, height)
            .translate(width / 2f, height / 2f, 0f)
            .scale(camera.zoom(), camera.zoom(), 1f)
            .translate(-camera.x(), camera.y(), 0f);
        orders.draw(squadProjection);
        sprites.render(members, squadProjection);
        squadBar.refresh(members, selected, hud.getWidth() - gameTimeHud.reservedWidth());
        gameTimeHud.refresh(paused);
        hud.act(delta);
        hud.draw();
    }

    private boolean isPaused() {
        return pauseMenu.getStage() != null;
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
        } else if (Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT)) {
            squad.toggle(member);
        } else {
            squad.select(member);
        }
    }

    private boolean handleWorldClick(int screenX, int screenY, int button) {
        if (button != Input.Buttons.LEFT && button != Input.Buttons.RIGHT) {
            return false;
        }
        hud.screenToStageCoordinates(pointer.set(screenX, screenY));
        var hovered = hud.hit(pointer.x, pointer.y, true);
        if (hovered != null && hovered != hud.getRoot()) {
            return false;
        }
        if (button == Input.Buttons.RIGHT) {
            return orders.begin(screenX, screenY);
        }
        orders.toWorld(pointer.set(screenX, screenY));
        float halfSize = SpriteRenderSystem.UNIT_SIZE / 2f;
        for (var member : session.squad().members().reversed()) {
            var position = member.get(Position.class);
            if (position != null && Math.abs(pointer.x - position.x()) <= halfSize
                && Math.abs(pointer.y - position.y()) <= halfSize) {
                select(member, false);
                return true;
            }
        }
        return false;
    }

    @Override
    public void pause() {
        orders.cancel();
    }

    @Override
    public void hide() {
        orders.cancel();
        if (Gdx.input.getInputProcessor() == input) {
            Gdx.input.setInputProcessor(null);
        }
    }

    @Override
    public void dispose() {
        orders.dispose();
        hud.dispose();
        sprites.dispose();
        backdrop.dispose();
    }
}
