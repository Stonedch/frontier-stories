package com.stonedch.frontierstories;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.Disposable;
import com.stonedch.frontierstories.audio.BackgroundMusic;
import com.stonedch.frontierstories.audio.UserInterfaceAudio;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.config.graphics.GraphicsSettings.Options;
import com.stonedch.frontierstories.config.graphics.GraphicsSettings.Resolution;
import com.stonedch.frontierstories.features.time.config.GameClockSettings;
import com.stonedch.frontierstories.data.background.BackdropData;
import com.stonedch.frontierstories.gameplay.NewGameSetup;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.save.SettingsSave;
import com.stonedch.frontierstories.screen.GameScreen;
import com.stonedch.frontierstories.screen.MainMenuScreen;
import com.stonedch.frontierstories.screen.SceneLoader.Scene;
import com.stonedch.frontierstories.screen.SceneLoader;
import com.stonedch.frontierstories.ui.kit.UiStyle;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;

import java.nio.file.Path;

public final class FrontierStories extends Game {
    private final SettingsLoader settings;
    private final GameClockSettings clockSettings = new GameClockSettings();
    private UiStyle ui;
    private Localization translations;
    private SceneLoader scenes;
    private SettingsSave settingsSave;
    private BackgroundMusic music;
    private UserInterfaceAudio userInterfaceAudio;
    private UiFonts fonts;
    private UiDrawables drawables;

    public FrontierStories(SettingsLoader settings) {
        this.settings = settings;
    }

    @Override
    public void create() {
        translations = new Localization(Gdx.files.internal("i18n"), settings.localization);
        settingsSave = new SettingsSave(Path.of(System.getProperty("user.home"), ".frontier-stories"),
            settings, translations);
        boolean savedGraphics = settingsSave.load();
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
        settingsSave.enableAutosave();
        try {
            if (settings.audio.enabled) {
                music = new BackgroundMusic(settings.audio);
                userInterfaceAudio = new UserInterfaceAudio(settings.audio);
            }
            fonts = new UiFonts(settings.fonts);
            drawables = new UiDrawables();
            ui = new UiStyle(settings.palette, fonts, drawables,
                userInterfaceAudio == null ? button -> {} : userInterfaceAudio::bind);
            scenes = new SceneLoader(this, settings, ui, translations);
        } catch (RuntimeException exception) {
            dispose();
            throw exception;
        }
        showMainMenu();
        scenes.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    private void showMainMenu() {
        scenes.changeScene(BackdropData::queueAssets,
            (assets, data) -> new Scene(new MainMenuScreen(assets, data, music, this::startGame,
                settings, ui, translations)));
    }

    private void startGame(NewGameSetup setup) {
        scenes.changeScene(BackdropData::queueAssets,
            (assets, data) -> {
                var session = setup.createSession(clockSettings, settings.unitStats);
                try {
                    var screen = new GameScreen(assets, data, session, music, this::showMainMenu, settings, ui,
                        translations);
                    return new Scene(screen, session::close);
                } catch (RuntimeException exception) {
                    session.close();
                    throw exception;
                }
            });
    }

    @Override
    public void resize(int width, int height) {
        if (scenes != null && width > 0 && height > 0) {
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
        if (settingsSave != null) {
            settingsSave.disableAutosave();
        }
        disposeResource(scenes);
        disposeResource(drawables);
        disposeResource(fonts);
        disposeResource(userInterfaceAudio);
        disposeResource(music);
        scenes = null;
        drawables = null;
        fonts = null;
        userInterfaceAudio = null;
        music = null;
    }

    private static void disposeResource(Disposable resource) {
        if (resource != null) {
            try {
                resource.dispose();
            } catch (RuntimeException exception) {
                Gdx.app.error("FrontierStories", "Could not dispose application resource", exception);
            }
        }
    }
}
