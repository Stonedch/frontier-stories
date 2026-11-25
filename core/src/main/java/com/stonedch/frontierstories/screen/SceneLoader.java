package com.stonedch.frontierstories.screen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.stonedch.frontierstories.config.display.DisplaySettings;
import com.stonedch.frontierstories.config.loading.LoadingSettings;
import com.stonedch.frontierstories.render.font.UiFonts;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

public final class SceneLoader implements Disposable {
    private final Game game;
    private final LoadingOverlay overlay;
    private final LoadingSettings settings;
    private AssetManager activeAssets;
    private AssetManager pendingAssets;
    private Supplier<Screen> createScreen;
    private InputProcessor sceneInput;
    private float elapsed;
    private float progress;
    private float opacity;
    private float revealOpacity;
    private boolean revealing;
    private boolean failed;

    public SceneLoader(Game game, DisplaySettings display, LoadingSettings settings, UiFonts fonts) {
        this.game = game;
        overlay = new LoadingOverlay(display, fonts);
        this.settings = settings;
    }

    public <T> boolean changeScene(Function<AssetManager, T> queueAssets, BiFunction<AssetManager, T, Screen> create) {
        if (pendingAssets != null || revealing) {
            return false;
        }

        elapsed = 0f;
        progress = 0f;
        opacity = game.getScreen() == null ? 1f : 0f;
        failed = false;
        sceneInput = Gdx.input.getInputProcessor();
        Gdx.input.setInputProcessor(null);

        try {
            var assets = new AssetManager();
            pendingAssets = assets;
            T data = queueAssets.apply(assets);
            createScreen = () -> create.apply(assets, data);
            return true;
        } catch (RuntimeException exception) {
            fail(exception);
            return false;
        }
    }

    public void resize(int width, int height) {
        overlay.resize(width, height);
    }

    public void render(float delta) {
        boolean transitioning = pendingAssets != null || revealing;
        Screen current = game.getScreen();
        if (current == null) {
            ScreenUtils.clear(0f, 0f, 0f, 1f);
        } else {
            current.render(transitioning ? 0f : delta);
        }

        if (transitioning || failed) {
            overlay.draw(opacity, progress, failed);
        }
        if (pendingAssets != null) {
            load(delta);
        } else if (revealing) {
            elapsed += delta;
            opacity = revealOpacity * (1f - Interpolation.sine.apply(Math.min(elapsed / settings.fadeDuration, 1f)));
            if (elapsed >= settings.fadeDuration) {
                revealing = false;
                failed = false;
                Gdx.input.setInputProcessor(sceneInput);
                sceneInput = null;
            }
        }
    }

    private void load(float delta) {
        elapsed += delta;
        if (game.getScreen() != null) {
            opacity = Interpolation.sine.apply(Math.min(elapsed / settings.fadeDuration, 1f));
        }
        Screen next;
        try {
            boolean loaded = pendingAssets.update();
            float target = Math.min(pendingAssets.getProgress(), elapsed / settings.minimumDuration);
            progress = Math.min(target, progress + delta / settings.progressDuration);
            if (!loaded || progress < 1f || opacity < 1f) {
                return;
            }
            next = Objects.requireNonNull(createScreen.get(), "Scene factory returned no screen");
        } catch (RuntimeException exception) {
            fail(exception);
            return;
        }
        Screen previous = game.getScreen();
        try {
            game.setScreen(next);
        } catch (RuntimeException exception) {
            game.setScreen(previous);
            Gdx.input.setInputProcessor(null);
            next.dispose();
            fail(exception);
            return;
        }
        sceneInput = Gdx.input.getInputProcessor();
        Gdx.input.setInputProcessor(null);

        var previousAssets = activeAssets;
        activeAssets = pendingAssets;
        pendingAssets = null;
        createScreen = null;
        beginReveal();
        if (previous != null) {
            previous.dispose();
        }
        if (previousAssets != null) {
            previousAssets.dispose();
        }
    }

    private void beginReveal() {
        elapsed = 0f;
        revealing = true;
        revealOpacity = opacity;
    }

    private void fail(RuntimeException exception) {
        Gdx.app.error("SceneLoader", "Could not load scene", exception);
        createScreen = null;
        if (pendingAssets != null) {
            pendingAssets.dispose();
            pendingAssets = null;
        }
        failed = true;
        if (game.getScreen() == null) {
            Gdx.input.setInputProcessor(sceneInput);
            sceneInput = null;
        } else {
            beginReveal();
        }
    }

    @Override
    public void dispose() {
        Screen current = game.getScreen();
        game.setScreen(null);
        if (current != null) {
            current.dispose();
        }
        if (activeAssets != null) {
            activeAssets.dispose();
        }
        if (pendingAssets != null) {
            pendingAssets.dispose();
        }
        overlay.dispose();
    }
}
