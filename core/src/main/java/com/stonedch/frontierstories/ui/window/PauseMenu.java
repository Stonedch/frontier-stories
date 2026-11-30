package com.stonedch.frontierstories.ui.window;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.DangerButton;
import com.stonedch.frontierstories.ui.kit.button.PrimaryButton;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.window.ConfirmationWindow;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;
import com.stonedch.frontierstories.ui.kit.window.MarkdownWindow;
import com.stonedch.frontierstories.ui.window.settings.SettingsWindow;

import java.util.LinkedHashMap;
import java.util.Map;

public final class PauseMenu extends FloatingWindow {
    private final Map<String, UiButton> buttons = new LinkedHashMap<>();
    private SettingsWindow settings;

    public PauseMenu(Runnable returnToMainMenu) {
        super(Localization.getInstance().get("pause.title"));
        setModal(true);
        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        var drawables = UiDrawables.getInstance();
        getContentTable().defaults().minWidth(250f).growX().height(38f).spaceBottom(6f);
        addButton("menu.continue", new PrimaryButton("", font, palette, drawables), this::requestClose);
        addButton("menu.quickSave", new UiButton("", font, palette, drawables), null);
        addButton("menu.saveGame", new UiButton("", font, palette, drawables), null);
        addButton("menu.loadGame", new UiButton("", font, palette, drawables), null);
        addButton("menu.settings", new UiButton("", font, palette, drawables), this::openSettings).padTop(10f);
        addButton("menu.guide", new UiButton("", font, palette, drawables), () -> openModal(new GuideWindow()));
        addButton("menu.credits", new UiButton("", font, palette, drawables), () -> openModal(new CreditsWindow()));
        addButton("menu.changelog", new UiButton("", font, palette, drawables), () ->
            openModal(new MarkdownWindow(Localization.getInstance().get("menu.changelog"), "CHANGELOG.md")));
        addButton("pause.mainMenu", new UiButton("", font, palette, drawables), () -> {
            var localization = Localization.getInstance();
            new ConfirmationWindow(localization.get("pause.mainMenu"), localization.get("pause.mainMenuPrompt"),
                localization.get("pause.mainMenu"), returnToMainMenu).open(getStage());
        }).padTop(10f);
        addButton("menu.quit", new DangerButton("", font, palette, drawables), () -> new QuitWindow().open(getStage()));
    }

    private void openSettings() {
        if (settings == null) {
            settings = new SettingsWindow();
        }
        openModal(settings);
    }

    private void openModal(FloatingWindow window) {
        window.setModal(true);
        window.open(getStage());
    }

    private Cell<UiButton> addButton(String key, UiButton button, Runnable action) {
        button.pad(0f, 10f, 0f, 10f);
        button.getLabel().setAlignment(Align.center);
        button.setDisabled(action == null);
        if (action != null) {
            button.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    action.run();
                }
            });
        }
        buttons.put(key, button);
        var cell = getContentTable().add(button);
        cell.row();
        return cell;
    }

    @Override
    protected void updateLanguage() {
        var localization = Localization.getInstance();
        getTitleLabel().setText(localization.get("pause.title"));
        buttons.forEach((key, button) -> button.setText(localization.get(key)));
    }
}
