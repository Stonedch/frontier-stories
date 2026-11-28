package com.stonedch.frontierstories.ui.components.settings;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.config.general.GeneralSettings;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;

public final class GeneralSettingsPage extends SettingsPage {
    private final GeneralSettings general = SettingsLoader.getInstance().general;
    private final UiLabel developerModeLabel;
    private final UiButton developerMode;

    public GeneralSettingsPage(Runnable onChange) {
        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        var drawables = UiDrawables.getInstance();
        developerModeLabel = new UiLabel("", font, palette.text);
        developerMode = new UiButton("", font, palette, drawables);
        developerMode.pad(0f, 12f, 0f, 12f);
        developerMode.getLabel().setAlignment(Align.center);
        var style = developerMode.getStyle();
        style.checked = style.down;
        style.checkedOver = style.checked;
        style.checkedFontColor = style.downFontColor;
        style.checkedOverFontColor = style.checkedFontColor;
        developerMode.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                updateButtonText();
                onChange.run();
            }
        });
        add(developerModeLabel).expandX().left().padRight(12f);
        add(developerMode).minWidth(110f).height(36f);
    }

    private boolean value() {
        return developerMode.isChecked();
    }

    private void setValue(boolean enabled) {
        developerMode.setChecked(enabled);
    }

    public void updateLanguage() {
        developerModeLabel.setText(Localization.getInstance().get("settings.developerMode"));
        updateButtonText();
    }

    private void updateButtonText() {
        developerMode.setText(Localization.getInstance().get(value() ? "ui.on" : "ui.off"));
    }

    @Override
    public boolean hasChanges() {
        return value() != general.developerMode();
    }

    @Override
    public boolean differsFromDefaults() {
        return value() != general.defaultDeveloperMode;
    }

    @Override
    public void resetToDefaults() {
        setValue(general.defaultDeveloperMode);
    }

    @Override
    public void loadCurrent() {
        setValue(general.developerMode());
    }

    @Override
    public void apply() {
        general.setDeveloperMode(value());
    }
}
