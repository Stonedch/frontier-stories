package com.stonedch.frontierstories;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.stonedch.frontierstories.audio.BackgroundMusic;
import com.stonedch.frontierstories.audio.UserInterfaceAudio;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.config.graphics.GraphicsSettings.Options;
import com.stonedch.frontierstories.config.graphics.GraphicsSettings.Resolution;
import com.stonedch.frontierstories.data.NewGameSetup;
import com.stonedch.frontierstories.data.background.BackdropData;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.save.SettingsSave;
import com.stonedch.frontierstories.screen.GameScreen;
import com.stonedch.frontierstories.screen.MainMenuScreen;
import com.stonedch.frontierstories.screen.SceneLoader;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;

public final class FrontierStories extends Game {
    private SceneLoader scenes;
    private BackgroundMusic music;
    private UserInterfaceAudio userInterfaceAudio;
    private UiFonts fonts;
    private UiDrawables drawables;

    @Override
    public void create() {
        var settings = SettingsLoader.getInstance();
        boolean savedGraphics = SettingsSave.load();
        fonts = UiFonts.initialize(settings.fonts);
        try {
            drawables = UiDrawables.initialize();
            scenes = new SceneLoader(this);
        } catch (RuntimeException exception) {
            if (drawables != null) {
                drawables.dispose();
            }
            fonts.dispose();
            throw exception;
        }
        var graphics = settings.graphics;
        var options = savedGraphics ? graphics.currentForCurrentMonitor() : graphics.defaultsForCurrentMonitor();
        boolean changeDisplay = options.fullscreen() || options.resolution().width() != Gdx.graphics.getWidth()
            || options.resolution().height() != Gdx.graphics.getHeight();
        if (graphics.apply(options, changeDisplay)) {
            graphics.confirm(options);
        } else {
            Gdx.app.error("GraphicsSettings", "Could not apply the startup display mode");
            var windowed = new Options(false,
                new Resolution(
                    Gdx.graphics.getWidth(), Gdx.graphics.getHeight()), options.vsync(), options.fpsLimit());
            graphics.apply(windowed, false);
            graphics.confirm(windowed);
        }
        SettingsSave.enableAutosave();
        if (settings.audio.enabled) {
            music = new BackgroundMusic(settings.audio);
            userInterfaceAudio = UserInterfaceAudio.initialize(settings.audio);
        }
        showMainMenu();
        scenes.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    private void showMainMenu() {
        scenes.changeScene(BackdropData::queueAssets,
            (assets, data) -> new MainMenuScreen(assets, data, music, this::startGame));
    }

    private void startGame(NewGameSetup setup) {
        scenes.changeScene(BackdropData::queueAssets,
            (assets, data) -> new GameScreen(assets, data, setup.createSession(), music, this::showMainMenu));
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
        if (music != null) {
            music.updateVolume();
        }
    }

    @Override
    public void dispose() {
        try {
            scenes.dispose();
        } finally {
            if (music != null) {
                music.dispose();
            }
            if (userInterfaceAudio != null) {
                userInterfaceAudio.dispose();
            }
            drawables.dispose();
            fonts.dispose();
        }
    }
}
