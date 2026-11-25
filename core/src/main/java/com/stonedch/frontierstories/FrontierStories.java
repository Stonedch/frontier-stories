package com.stonedch.frontierstories;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.stonedch.frontierstories.camera.CameraController;
import com.stonedch.frontierstories.camera.CameraInputAdapter;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.render.background.SpaceBackdrop;

public final class FrontierStories extends ApplicationAdapter {
    private final OrthographicCamera screenCamera = new OrthographicCamera();
    private final ExtendViewport viewport;
    private final CameraController camera;
    private final CameraInputAdapter cameraInput;
    private SpaceBackdrop backdrop;
    private double animationTime;

    public FrontierStories() {
        var settings = SettingsLoader.getInstance();
        viewport = new ExtendViewport(settings.display.viewportWidth, settings.display.viewportHeight, screenCamera);
        camera = new CameraController(settings.camera, settings.controls);
        cameraInput = new CameraInputAdapter(camera);
    }

    @Override
    public void create() {
        screenCamera.setToOrtho(true, viewport.getMinWorldWidth(), viewport.getMinWorldHeight());
        backdrop = new SpaceBackdrop();
        Gdx.input.setInputProcessor(cameraInput);
    }

    @Override
    public void resize(int width, int height) {
        if (width > 0 && height > 0) {
            viewport.update(width, height, true);
        }
    }

    @Override
    public void render() {
        float delta = Gdx.graphics.getDeltaTime();
        animationTime += delta;
        camera.update(Gdx.input, delta);
        ScreenUtils.clear(0f, 0f, 0f, 1f);
        backdrop.draw(screenCamera.combined, viewport.getWorldWidth(), viewport.getWorldHeight(),
            camera.x(), camera.y(), camera.zoom(), animationTime);
    }

    @Override
    public void dispose() {
        if (Gdx.input.getInputProcessor() == cameraInput) {
            Gdx.input.setInputProcessor(null);
        }
        backdrop.dispose();
    }
}
