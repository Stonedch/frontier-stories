package com.stonedch.frontierstories.config.general;

import com.badlogic.gdx.Gdx;
import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

public final class GeneralSettings implements SettingsSection {
    private static final String PREFERENCES = "frontier-stories-settings";
    private static final String DEVELOPER_MODE = "developerMode";

    public final boolean defaultDeveloperMode = SettingsProperties.load("/config/general.properties").flag(DEVELOPER_MODE);

    public boolean developerMode() {
        return Gdx.app.getPreferences(PREFERENCES).getBoolean(DEVELOPER_MODE, defaultDeveloperMode);
    }

    public void saveDeveloperMode(boolean enabled) {
        var preferences = Gdx.app.getPreferences(PREFERENCES);
        preferences.putBoolean(DEVELOPER_MODE, enabled);
        preferences.flush();
    }
}
