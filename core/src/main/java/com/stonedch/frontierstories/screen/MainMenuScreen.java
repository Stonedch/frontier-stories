package com.stonedch.frontierstories.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.stonedch.frontierstories.audio.BackgroundMusic;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.data.background.BackdropData;
import com.stonedch.frontierstories.data.prototype.ScenarioPrototype;
import com.stonedch.frontierstories.data.prototype.StorytellerPrototype;
import com.stonedch.frontierstories.gameplay.NewGameSetup;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.background.SpaceBackdrop;
import com.stonedch.frontierstories.ui.components.MusicPlayer;
import com.stonedch.frontierstories.ui.kit.UiStage;
import com.stonedch.frontierstories.ui.kit.UiStyle;
import com.stonedch.frontierstories.ui.kit.button.DangerButton;
import com.stonedch.frontierstories.ui.kit.button.PrimaryButton;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.panel.BlurredPanel;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;
import com.stonedch.frontierstories.ui.kit.text.UiTitle;
import com.stonedch.frontierstories.ui.kit.window.MarkdownWindow;
import com.stonedch.frontierstories.ui.window.CreditsWindow;
import com.stonedch.frontierstories.ui.window.GuideWindow;
import com.stonedch.frontierstories.ui.window.LanguagePicker;
import com.stonedch.frontierstories.ui.window.NewGameWindow;
import com.stonedch.frontierstories.ui.window.QuitWindow;
import com.stonedch.frontierstories.ui.window.settings.SettingsWindow;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

public final class MainMenuScreen extends ScreenAdapter {
    private final SpaceBackdrop backdrop;
    private final ExtendViewport backdropViewport;
    private final UiStage stage;
    private final BlurredPanel panel;
    private final Table controls = new Table();
    private final Vector2 panelEdge = new Vector2();
    private final Map<String, UiButton> menuButtons = new LinkedHashMap<>();
    private final UiButton languageButton;
    private final Matrix4 backdropProjection = new Matrix4();
    private double animationTime;
    private final Localization translations;

    public MainMenuScreen(AssetManager assets, BackdropData data, BackgroundMusic music,
                          Consumer<NewGameSetup> startGame, SettingsLoader settings, UiStyle ui,
                          Localization translations) {
        this.translations = translations;
        var display = settings.display;
        var palette = ui.palette();
        var fonts = ui.fonts();
        backdropViewport = new ExtendViewport(display.viewportWidth, display.viewportHeight);
        backdropViewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        backdrop = new SpaceBackdrop(assets, data);
        try {
            stage = new UiStage(display.viewportWidth, display.viewportHeight, settings.userInterface, translations);
        } catch (RuntimeException exception) {
            backdrop.dispose();
            throw exception;
        }
        try {
            panel = new BlurredPanel();
        } catch (RuntimeException exception) {
            stage.dispose();
            backdrop.dispose();
            throw exception;
        }
        try {
            var title = new UiTitle(display.windowTitle, fonts.secondary(), palette);
            var buttonFont = fonts.primary();

            controls.defaults().minWidth(226f).uniformX().fillX().height(36f).space(4f);
            var newGame = menuButton("menu.newGame", new PrimaryButton(ui, ""));
            var newGameWindow = new NewGameWindow(ui, translations, StorytellerPrototype.loadAll(),
                ScenarioPrototype.loadAll(), startGame, settings.unitStats);
            newGame.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    stage.setKeyboardFocus(newGame);
                    newGameWindow.open(stage);
                }
            });
            controls.add(newGame).height(42f).row();
            var resume = menuButton("menu.continue", new UiButton(ui, ""));
            resume.setDisabled(true);
            controls.add(resume).row();
            controls.add(menuButton("menu.loadGame", new UiButton(ui, ""))).row();
            var settingsWindow = new SettingsWindow(ui, translations, settings);
            var settingsButton = menuButton("menu.settings", new UiButton(ui, ""));
            settingsButton.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    stage.setKeyboardFocus(settingsButton);
                    settingsWindow.open(stage);
                }
            });
            controls.add(settingsButton).padTop(10f).row();
            var guideWindow = new GuideWindow(ui, translations);
            var guide = menuButton("menu.guide", new UiButton(ui, ""));
            guide.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    stage.setKeyboardFocus(guide);
                    guideWindow.open(stage);
                }
            });
            controls.add(guide).row();
            var creditsWindow = new CreditsWindow(ui, translations);
            var credits = menuButton("menu.credits", new UiButton(ui, ""));
            credits.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    stage.setKeyboardFocus(credits);
                    creditsWindow.open(stage);
                }
            });
            controls.add(credits).row();
            var changes = menuButton("menu.changelog", new UiButton(ui, ""));
            changes.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    stage.setKeyboardFocus(changes);
                    new MarkdownWindow(ui, translations, translations.get("menu.changelog"), "CHANGELOG.md").open(stage);
                }
            });
            controls.add(changes).row();
            var quit = menuButton("menu.quit", new DangerButton(ui, ""));
            quit.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    stage.setKeyboardFocus(quit);
                    new QuitWindow(ui, translations).open(stage);
                }
            });
            controls.add(quit).padTop(10f);

            var layout = new Table();
            layout.setFillParent(true);
            layout.pad(ScreenLayout.VERTICAL_MARGIN, ScreenLayout.HORIZONTAL_MARGIN,
                ScreenLayout.VERTICAL_MARGIN, ScreenLayout.HORIZONTAL_MARGIN);
            layout.add(title).height(ScreenLayout.TITLE_HEIGHT).expandX().left();
            if (music != null) {
                var player = new MusicPlayer(ui, translations, music);
                layout.add(player).fillX().top();
                stage.bindLanguage(player::refreshLanguage);
            }
            layout.row();
            layout.add().expand();
            layout.add(controls).right().row();
            languageButton = new UiButton(ui, translations.languageName());
            languageButton.getLabel().setEllipsis(true);
            var languagePicker = new LanguagePicker(ui, translations);
            languageButton.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    stage.setKeyboardFocus(languageButton);
                    languagePicker.open(stage);
                }
            });
            layout.add(languageButton).minWidth(116f).height(32f).left();
            var buildInfo = SettingsProperties.load("/build-info.properties");
            var versionLabel = new UiLabel("v" + buildInfo.text("version"), buttonFont, palette.mutedText);
            layout.add(versionLabel).right();
            stage.addActor(layout);
            stage.bindLanguage(this::updateLanguage);
        } catch (RuntimeException exception) {
            try {
                dispose();
            } catch (RuntimeException cleanupFailure) {
                exception.addSuppressed(cleanupFailure);
            }
            throw exception;
        }
    }

    private UiButton menuButton(String key, UiButton button) {
        menuButtons.put(key, button);
        return button;
    }

    private void updateLanguage() {
        var localization = translations;
        menuButtons.forEach((key, button) -> button.setText(localization.get(key)));
        languageButton.setText(localization.languageName());
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void hide() {
        stage.cancelTouchFocus();
        if (Gdx.input.getInputProcessor() == stage) {
            Gdx.input.setInputProcessor(null);
        }
    }

    @Override
    public void resize(int width, int height) {
        if (width > 0 && height > 0) {
            backdropViewport.update(width, height, true);
        }
        stage.resize(width, height);
    }

    @Override
    public void render(float delta) {
        if (Gdx.graphics.getBackBufferWidth() <= 0 || Gdx.graphics.getBackBufferHeight() <= 0) {
            return;
        }
        stage.act(delta);
        float panelPadding = ScreenLayout.HORIZONTAL_MARGIN / 2f;
        panelEdge.set(-panelPadding, 0f);
        controls.localToStageCoordinates(panelEdge);
        stage.getViewport().project(panelEdge);

        float panelLeft = panelEdge.x / Gdx.graphics.getWidth();
        panelEdge.set(controls.getWidth() + panelPadding, 0f);
        controls.localToStageCoordinates(panelEdge);
        stage.getViewport().project(panelEdge);
        float panelRight = panelEdge.x / Gdx.graphics.getWidth();

        var viewport = backdropViewport;
        float height = viewport.getWorldHeight();
        backdropProjection.set(viewport.getCamera().combined).translate(0f, height, 0f).scale(1f, -1f, 1f);
        animationTime += delta;
        panel.begin();
        ScreenUtils.clear(0f, 0f, 0f, 1f);
        backdrop.draw(backdropProjection, viewport.getWorldWidth(), height, 0f, 0f, 1f, animationTime);
        panel.end(panelLeft, panelRight);
        stage.draw();
    }

    @Override
    public void dispose() {
        try {
            panel.dispose();
        } finally {
            try {
                stage.dispose();
            } finally {
                backdrop.dispose();
            }
        }
    }
}
