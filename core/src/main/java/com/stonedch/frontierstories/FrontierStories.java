package com.stonedch.frontierstories;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.stonedch.frontierstories.render.background.SpaceBackdrop;

public final class FrontierStories extends ApplicationAdapter {
    private final OrthographicCamera camera = new OrthographicCamera();
    private final ExtendViewport viewport;
    private SpaceBackdrop backdrop;
    private double animationTime;

    public FrontierStories(GameSettings settings) {
        viewport = new ExtendViewport(settings.viewportWidth(), settings.viewportHeight(), camera);
    }

    @Override
    public void create() {
        camera.setToOrtho(true, viewport.getMinWorldWidth(), viewport.getMinWorldHeight());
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
        animationTime += Gdx.graphics.getDeltaTime();
        ScreenUtils.clear(0f, 0f, 0f, 1f);
        backdrop.draw(camera.combined, viewport.getWorldWidth(), viewport.getWorldHeight(), 0, 0, animationTime);
    }

    @Override
    public void dispose() {
        backdrop.dispose();
    }
}
