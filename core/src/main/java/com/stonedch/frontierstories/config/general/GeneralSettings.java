package com.stonedch.frontierstories.config.general;

import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

public final class GeneralSettings implements SettingsSection {
    private Runnable onChange = () -> {};

    public void onChange(Runnable callback) {
        onChange = java.util.Objects.requireNonNull(callback);
    }

    private static final String DEVELOPER_MODE = "developerMode";

    public final boolean defaultDeveloperMode = SettingsProperties.load("/config/general.properties").flag(DEVELOPER_MODE);

    private boolean developerMode = defaultDeveloperMode;

    public boolean developerMode() {
        return developerMode;
    }

    public void setDeveloperMode(boolean enabled) {
        if (developerMode != enabled) {
            developerMode = enabled;
            onChange.run();
        }
    }
}
