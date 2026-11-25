package com.stonedch.frontierstories.config.fonts;

import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

public final class FontSettings implements SettingsSection {
    public final String primary;
    public final String secondary;

    public FontSettings() {
        var fonts = SettingsProperties.load("/config/fonts.properties");
        primary = fonts.text("primary");
        secondary = fonts.text("secondary");
    }
}
