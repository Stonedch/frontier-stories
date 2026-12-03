package com.stonedch.frontierstories.ui.window;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.ui.kit.UiStyle;
import com.stonedch.frontierstories.ui.kit.button.DangerButton;
import com.stonedch.frontierstories.ui.kit.button.PrimaryButton;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.window.ConfirmationWindow;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;
import com.stonedch.frontierstories.ui.kit.window.MarkdownWindow;
import com.stonedch.frontierstories.ui.window.settings.SettingsWindow;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class PauseMenu extends FloatingWindow {
    private final Map<String, UiButton> buttons = new LinkedHashMap<>();
    private SettingsWindow settings;
    private final Supplier<SettingsWindow> settingsFactory;

    public PauseMenu(UiStyle ui, Localization translations, Runnable returnToMainMenu, Supplier<SettingsWindow> settingsFactory) {
        super(ui, translations, translations.get("pause.title"));
        this.settingsFactory = settingsFactory;
        setModal(true);
        getContentTable().defaults().minWidth(250f).growX().height(38f).spaceBottom(6f);
        addButton("menu.continue", new PrimaryButton(ui, ""), this::requestClose);
        addButton("menu.quickSave", new UiButton(ui, ""), null);
        addButton("menu.saveGame", new UiButton(ui, ""), null);
        addButton("menu.loadGame", new UiButton(ui, ""), null);
        addButton("menu.settings", new UiButton(ui, ""), this::openSettings).padTop(10f);
        addButton("menu.guide", new UiButton(ui, ""), () -> openModal(new GuideWindow(ui, translations)));
        addButton("menu.credits", new UiButton(ui, ""), () -> openModal(new CreditsWindow(ui, translations)));
        addButton("menu.changelog", new UiButton(ui, ""), () ->
            openModal(new MarkdownWindow(ui, translations, translations.get("menu.changelog"), "CHANGELOG.md")));
        addButton("pause.mainMenu", new UiButton(ui, ""), () -> {
            var localization = translations;
            new ConfirmationWindow(ui, translations, localization.get("pause.mainMenu"), localization.get("pause.mainMenuPrompt"),
                localization.get("pause.mainMenu"), returnToMainMenu).open(getStage());
        }).padTop(10f);
        addButton("menu.quit", new DangerButton(ui, ""), () -> new QuitWindow(ui, translations).open(getStage()));
    }

    private void openSettings() {
        if (settings == null) {
            settings = settingsFactory.get();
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
        var localization = translations;
        getTitleLabel().setText(localization.get("pause.title"));
        buttons.forEach((key, button) -> button.setText(localization.get(key)));
    }
}
