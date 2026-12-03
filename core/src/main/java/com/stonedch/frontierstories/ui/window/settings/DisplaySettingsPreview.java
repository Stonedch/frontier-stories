package com.stonedch.frontierstories.ui.window.settings;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.TimeUtils;
import com.stonedch.frontierstories.config.graphics.GraphicsSettings.Options;
import com.stonedch.frontierstories.config.graphics.GraphicsSettings.Resolution;
import com.stonedch.frontierstories.config.graphics.GraphicsSettings;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.ui.kit.UiStyle;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;
import com.stonedch.frontierstories.ui.kit.window.ConfirmationWindow;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;

final class DisplaySettingsPreview {
    private final UiStyle ui;
    private final Localization translations;
    private static final long DISPLAY_PREVIEW_MILLIS = 15_000L;

    private final GraphicsSettings graphics;

    DisplaySettingsPreview(UiStyle ui, Localization translations, GraphicsSettings graphics) {
        this.ui = ui;
        this.translations = translations;
        this.graphics = graphics;
    }

    void apply(Options draft, Stage stage, Runnable onComplete) {
        var rollback = currentDisplay(graphics.current());
        boolean changeDisplay = draft.changesDisplayFrom(graphics.current()) || draft.fullscreen() != rollback.fullscreen();
        if (!graphics.apply(draft, changeDisplay)) {
            restoreGraphics(rollback, onComplete);
            showGraphicsError(stage, "graphics.applyFailed");
            return;
        }
        if (!changeDisplay) {
            confirmGraphics(draft, onComplete);
            return;
        }

        var localization = translations;
        long openedAt = TimeUtils.millis();
        var confirmation = new ConfirmationWindow(ui, translations, localization.get("graphics.keepTitle"),
            localization.get("graphics.keepPrompt"), localization.get("graphics.keep"),
            () -> {
                if (TimeUtils.timeSinceMillis(openedAt) < DISPLAY_PREVIEW_MILLIS) {
                    confirmGraphics(draft, onComplete);
                } else {
                    restoreGraphics(rollback, onComplete);
                }
            }, () -> restoreGraphics(rollback, onComplete)) {
            @Override
            public void act(float delta) {
                super.act(delta);
                if (TimeUtils.timeSinceMillis(openedAt) >= DISPLAY_PREVIEW_MILLIS) {
                    requestClose();
                }
            }
        };
        confirmation.open(stage);
    }

    private void confirmGraphics(Options draft, Runnable onComplete) {
        graphics.confirm(draft);
        onComplete.run();
    }

    private void restoreGraphics(Options rollback, Runnable onComplete) {
        if (!graphics.apply(rollback, true)) {
            Gdx.app.error("GraphicsSettings", "Could not restore the previous display mode");
            var size = graphics.defaults.resolution();
            var windowed = new Options(false, size, rollback.vsync(), rollback.fpsLimit());
            if (graphics.apply(windowed, true)) {
                graphics.confirm(windowed);
            }
        }
        onComplete.run();
    }

    private static Options currentDisplay(Options applied) {
        var display = Gdx.graphics;
        var size = new Resolution(display.getWidth(), display.getHeight());
        if (display.isFullscreen()) {
            var mode = display.getDisplayMode(display.getMonitor());
            size = new Resolution(mode.width, mode.height);
        }
        return new Options(display.isFullscreen(), size, applied.vsync(), applied.fpsLimit());
    }

    private void showGraphicsError(Stage stage, String key) {
        var localization = translations;
        var window = new GraphicsErrorWindow(ui, translations, localization.get("settings.graphics"), localization.get(key));
        window.open(stage);
    }

    private static final class GraphicsErrorWindow extends FloatingWindow {
        GraphicsErrorWindow(UiStyle ui, Localization translations, String title, String message) {
            super(ui, translations, title);
            setModal(true);
            var palette = ui.palette();
            getContentTable().add(new UiLabel(message, ui.fonts().primary(), palette.text));
        }
    }
}
