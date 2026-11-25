package com.stonedch.frontierstories;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.data.background.BackdropData;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.screen.GameScreen;
import com.stonedch.frontierstories.screen.SceneLoader;

public final class FrontierStories extends Game {
    private SceneLoader scenes;
    private UiFonts fonts;

    @Override
    public void create() {
        var settings = SettingsLoader.getInstance();
        fonts = new UiFonts(settings.fonts);
        try {
            scenes = new SceneLoader(this, settings.display, settings.loading, fonts);
        } catch (RuntimeException exception) {
            fonts.dispose();
            throw exception;
        }
        scenes.changeScene(BackdropData::queueAssets, GameScreen::new);
        scenes.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override
    public void resize(int width, int height) {
        if (width > 0 && height > 0) {
            super.resize(width, height);
            scenes.resize(width, height);
        }
    }

    @Override
    public void render() {
        scenes.render(Gdx.graphics.getDeltaTime());
    }

    @Override
    public void dispose() {
        try {
            scenes.dispose();
        } finally {
            fonts.dispose();
        }
    }
}
