package com.stonedch.frontierstories.config.general;

import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;
import com.stonedch.frontierstories.save.SettingsSave;

public final class GeneralSettings implements SettingsSection {
    private static final String DEVELOPER_MODE = "developerMode";

    public final boolean defaultDeveloperMode = SettingsProperties.load("/config/general.properties").flag(DEVELOPER_MODE);

    private boolean developerMode = defaultDeveloperMode;

    public boolean developerMode() {
        return developerMode;
    }

    public void setDeveloperMode(boolean enabled) {
        if (developerMode != enabled) {
            developerMode = enabled;
            SettingsSave.settingsChanged();
        }
    }
}
