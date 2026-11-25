package com.stonedch.frontierstories.config.localization;

import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

import java.util.Locale;

public final class LocalizationSettings implements SettingsSection {
    public final Locale defaultLocale;

    public LocalizationSettings() {
        var localization = SettingsProperties.load("/config/localization.properties");
        String language = localization.text("defaultLanguage");
        defaultLocale = switch (language == null ? "en" : language.strip().toLowerCase(Locale.ROOT)) {
            case "", "en" -> Locale.ENGLISH;
            case "ru" -> Locale.forLanguageTag("ru");
            default -> throw new IllegalArgumentException("defaultLanguage in localization.properties must be en or ru");
        };
    }
}
