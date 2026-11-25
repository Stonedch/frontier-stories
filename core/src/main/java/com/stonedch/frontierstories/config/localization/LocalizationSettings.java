package com.stonedch.frontierstories.config.localization;

import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

public final class LocalizationSettings implements SettingsSection {
    public final String defaultLanguage;

    public LocalizationSettings() {
        var localization = SettingsProperties.load("/config/localization.properties");
        String language = localization.text("defaultLanguage");
        if (language == null || language.isBlank()) {
            throw new IllegalArgumentException("defaultLanguage in localization.properties is required");
        }
        defaultLanguage = language.strip();
    }
}
