package com.stonedch.frontierstories;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.stonedch.frontierstories.camera.CameraController;
import com.stonedch.frontierstories.config.CameraSettings;
import com.stonedch.frontierstories.config.ControlSettings;
import com.stonedch.frontierstories.config.DisplaySettings;
import com.stonedch.frontierstories.render.background.SpaceBackdrop;

public final class FrontierStories extends ApplicationAdapter {
    private final OrthographicCamera screenCamera = new OrthographicCamera();
    private final ExtendViewport viewport;
    private final CameraController camera;
    private SpaceBackdrop backdrop;
    private double animationTime;

    public FrontierStories(DisplaySettings display, CameraSettings cameraSettings, ControlSettings controls) {
        viewport = new ExtendViewport(display.viewportWidth(), display.viewportHeight(), screenCamera);
        camera = new CameraController(cameraSettings, controls);
    }

    @Override
    public void create() {
        screenCamera.setToOrtho(true, viewport.getMinWorldWidth(), viewport.getMinWorldHeight());
        backdrop = new SpaceBackdrop();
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
            camera.x(), camera.y(), animationTime);
    }

    @Override
    public void dispose() {
        backdrop.dispose();
    }
}
