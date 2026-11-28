package com.stonedch.frontierstories.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.stonedch.frontierstories.camera.CameraController;
import com.stonedch.frontierstories.camera.CameraInputAdapter;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.data.background.BackdropData;
import com.stonedch.frontierstories.ecs.World;
import com.stonedch.frontierstories.render.background.SpaceBackdrop;

public final class GameScreen extends ScreenAdapter {
    private final OrthographicCamera screenCamera = new OrthographicCamera();
    private final ExtendViewport viewport;
    private final CameraController camera;
    private final CameraInputAdapter cameraInput;
    private final SpaceBackdrop backdrop;
    private final World world = new World();
    private double animationTime;

    public GameScreen(AssetManager assets, BackdropData backdropData) {
        var settings = SettingsLoader.getInstance();
        viewport = new ExtendViewport(settings.display.viewportWidth, settings.display.viewportHeight, screenCamera);
        camera = new CameraController(settings.camera, settings.controls);
        cameraInput = new CameraInputAdapter(camera);
        screenCamera.setToOrtho(true, viewport.getMinWorldWidth(), viewport.getMinWorldHeight());
        backdrop = new SpaceBackdrop(assets, backdropData);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(cameraInput);
    }

    @Override
    public void resize(int width, int height) {
        if (width > 0 && height > 0) {
            viewport.update(width, height, true);
        }
    }

    @Override
    public void render(float delta) {
        viewport.apply();
        animationTime += delta;
        world.update(delta);
        camera.update(Gdx.input, delta);
        ScreenUtils.clear(0f, 0f, 0f, 1f);
        backdrop.draw(screenCamera.combined, viewport.getWorldWidth(), viewport.getWorldHeight(),
            camera.x(), camera.y(), camera.zoom(), animationTime);
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == cameraInput) {
            Gdx.input.setInputProcessor(null);
        }
    }

    @Override
    public void dispose() {
        backdrop.dispose();
    }
}
