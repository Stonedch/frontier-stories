package com.stonedch.frontierstories.ui.components.settings;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.stonedch.frontierstories.config.ui.InterfaceSettings;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.ui.kit.UiStyle;
import com.stonedch.frontierstories.ui.kit.button.UiSelectBox;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;

import java.util.List;

public final class InterfaceSettingsPage extends SettingsPage {
    private final UiStyle ui;
    private final Localization translations;
    private final List<String> languageCodes;
    private final UiLabel languageLabel;
    private final UiSelectBox<String> languageSelect;
    private final UiLabel scaleLabel;
    private final UiSelectBox<String> scaleSelect;
    private final InterfaceSettings userInterface;
    private String appliedLanguage;

    public InterfaceSettingsPage(UiStyle ui, Localization translations, InterfaceSettings userInterface, Runnable onChange) {
        this.ui = ui;
        this.translations = translations;
        this.userInterface = userInterface;
        var palette = ui.palette();
        var font = ui.fonts().primary();
        var drawables = ui.drawables();
        var localization = translations;
        languageCodes = List.copyOf(localization.languages().keySet());
        languageLabel = new UiLabel("", font, palette.text);
        languageSelect = new UiSelectBox<>(font, palette, drawables);
        languageSelect.setItems(localization.languages().values().toArray(String[]::new));
        appliedLanguage = localization.language();
        selectLanguage(appliedLanguage);
        scaleLabel = new UiLabel("", font, palette.text);
        scaleSelect = new UiSelectBox<>(font, palette, drawables);
        scaleSelect.setItems(userInterface.scaleOptions.stream().map(percent -> percent + "%").toArray(String[]::new));
        selectScale(userInterface.scalePercent());
        for (var selector : List.of(languageSelect, scaleSelect)) {
            selector.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (event.getTarget() == selector) {
                        onChange.run();
                    }
                }
            });
        }
        defaults().spaceBottom(6f);
        add(languageLabel).expandX().left().padRight(12f);
        add(languageSelect).fillX().height(34f).row();
        add(scaleLabel).expandX().left().padRight(12f);
        add(scaleSelect).fillX().height(34f);
    }

    @Override
    public boolean closeOpenSelector() {
        for (var selector : List.of(languageSelect, scaleSelect)) {
            if (selector.getList().isTouchable()) {
                selector.hideScrollPane();
                return true;
            }
        }
        return false;
    }

    public void updateLanguage(boolean windowOpen) {
        var localization = translations;
        languageLabel.setText(localization.get("ui.language"));
        scaleLabel.setText(localization.get("settings.interfaceScale"));
        if (!windowOpen || appliedLanguage.equals(selectedLanguage())) {
            selectLanguage(localization.language());
        }
        appliedLanguage = localization.language();
    }

    private int selectedScale() {
        return userInterface.scaleOptions.get(scaleSelect.getSelectedIndex());
    }

    private void selectScale(int percent) {
        scaleSelect.setSelectedIndex(userInterface.scaleOptions.indexOf(percent));
    }

    private String selectedLanguage() {
        return languageCodes.get(languageSelect.getSelectedIndex());
    }

    private void selectLanguage(String code) {
        languageSelect.setSelectedIndex(languageCodes.indexOf(code));
    }

    @Override
    public boolean hasChanges() {
        return !selectedLanguage().equals(translations.language())
            || selectedScale() != userInterface.scalePercent();
    }

    @Override
    public boolean differsFromDefaults() {
        return !selectedLanguage().equals(translations.defaultLanguage())
            || selectedScale() != userInterface.defaultScalePercent;
    }

    @Override
    public void resetToDefaults() {
        selectLanguage(translations.defaultLanguage());
        selectScale(userInterface.defaultScalePercent);
    }

    @Override
    public void loadCurrent() {
        selectLanguage(translations.language());
        selectScale(userInterface.scalePercent());
    }

    @Override
    public void apply() {
        translations.selectLanguage(selectedLanguage());
        userInterface.setScalePercent(selectedScale());
    }
}
