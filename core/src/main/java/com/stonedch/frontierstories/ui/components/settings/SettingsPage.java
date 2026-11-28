package com.stonedch.frontierstories.ui.components.settings;

import com.badlogic.gdx.scenes.scene2d.ui.Table;

public abstract class SettingsPage extends Table {
    public boolean hasChanges() {
        return false;
    }

    public boolean differsFromDefaults() {
        return false;
    }

    public void resetToDefaults() {
    }

    public void loadCurrent() {
    }

    public void apply() {
    }

    public boolean closeOpenSelector() {
        return false;
    }
}
