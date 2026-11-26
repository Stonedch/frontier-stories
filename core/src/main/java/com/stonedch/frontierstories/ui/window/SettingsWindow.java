package com.stonedch.frontierstories.ui.window;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.config.general.GeneralSettings;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.PrimaryButton;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;
import com.stonedch.frontierstories.ui.kit.window.ConfirmationWindow;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;

import java.util.LinkedHashMap;
import java.util.Map;

public final class SettingsWindow extends FloatingWindow {
    private static final String GENERAL_TAB = "settings.general";

    private final Map<String, UiButton> tabs = new LinkedHashMap<>();
    private final GeneralSettings general = SettingsLoader.getInstance().general;
    private final UiLabel developerModeLabel;
    private final UiButton developerMode;
    private final UiButton resetButton;
    private final UiButton saveButton;
    private String activeTab;

    public SettingsWindow() {
        super(Localization.getInstance().get("menu.settings"));
        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        var drawables = UiDrawables.getInstance();
        var content = getContentTable();
        var tabBar = new Table();
        tabBar.defaults().growX().uniformX().height(36f).space(4f);
        content.add(tabBar).growX().row();
        var pageCell = content.add((Table) null).grow().minHeight(220f).prefWidth(560f).padTop(12f);
        content.row();
        var actions = new Table();
        actions.defaults().minWidth(110f).height(36f).space(8f);
        resetButton = new UiButton("", font, palette, drawables);
        saveButton = new PrimaryButton("", font, palette, drawables);
        for (var button : new UiButton[]{resetButton, saveButton}) {
            button.pad(0f, 12f, 0f, 12f);
            button.getLabel().setAlignment(Align.center);
            button.setDisabled(true);
            actions.add(button);
        }
        content.add(actions).right().padTop(12f);
        var selection = new ButtonGroup<UiButton>();

        developerModeLabel = new UiLabel("", font, palette.text);
        developerMode = new UiButton("", font, palette, drawables);
        developerMode.pad(0f, 12f, 0f, 12f);
        developerMode.getLabel().setAlignment(Align.center);
        styleSelection(developerMode);
        developerMode.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                updateGeneralControls();
            }
        });
        resetButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                developerMode.setChecked(general.defaultDeveloperMode);
            }
        });
        saveButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                general.saveDeveloperMode(developerMode.isChecked());
                updateGeneralControls();
            }
        });

        for (String key : new String[]{GENERAL_TAB, "settings.interface", "settings.graphics",
            "settings.audio", "settings.controls"}) {
            var tab = new UiButton("", font, palette, drawables);
            tab.pad(0f, 10f, 0f, 10f);
            tab.getLabel().setAlignment(Align.center);
            tab.getLabel().setEllipsis(true);
            styleSelection(tab);

            var page = new Table();
            page.top().left();
            if (GENERAL_TAB.equals(key)) {
                page.add(developerModeLabel).expandX().left().padRight(12f);
                page.add(developerMode).minWidth(110f).height(36f);
            }
            tab.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (tab.isChecked()) {
                        pageCell.setActor(page);
                        activeTab = key;
                        updateGeneralControls();
                    }
                }
            });
            selection.add(tab);
            tabs.put(key, tab);
            tabBar.add(tab);
        }
        updateLanguage();
    }

    @Override
    public void open(Stage stage) {
        if (getStage() != stage) {
            developerMode.setChecked(general.developerMode());
        }
        super.open(stage);
    }

    @Override
    protected void requestClose() {
        if (!hasUnsavedChanges()) {
            super.requestClose();
            return;
        }
        var localization = Localization.getInstance();
        new ConfirmationWindow(localization.get("settings.unsavedTitle"), localization.get("settings.unsavedPrompt"),
            localization.get("settings.discard"), () -> hide(null)).open(getStage());
    }

    public void updateLanguage() {
        var localization = Localization.getInstance();
        getTitleLabel().setText(localization.get("menu.settings"));
        tabs.forEach((key, tab) -> tab.setText(localization.get(key)));
        resetButton.setText(localization.get("settings.reset"));
        saveButton.setText(localization.get("settings.save"));
        developerModeLabel.setText(localization.get("settings.developerMode"));
        updateGeneralControls();
    }

    private void updateGeneralControls() {
        boolean enabled = developerMode.isChecked();
        developerMode.setText(Localization.getInstance().get(enabled ? "ui.on" : "ui.off"));
        boolean inGeneral = GENERAL_TAB.equals(activeTab);
        resetButton.setDisabled(!inGeneral || enabled == general.defaultDeveloperMode);
        saveButton.setDisabled(!inGeneral || !hasUnsavedChanges());
    }

    private boolean hasUnsavedChanges() {
        return developerMode.isChecked() != general.developerMode();
    }

    private static void styleSelection(UiButton button) {
        var style = button.getStyle();
        style.checked = style.down;
        style.checkedOver = style.checked;
        style.checkedFontColor = style.downFontColor;
        style.checkedOverFontColor = style.checkedFontColor;
    }
}
