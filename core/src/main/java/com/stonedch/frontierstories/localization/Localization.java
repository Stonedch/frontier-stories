package com.stonedch.frontierstories.localization;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.I18NBundle;
import com.stonedch.frontierstories.config.SettingsLoader;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Locale;
import java.util.Properties;

public final class Localization {
    private static final Localization INSTANCE = new Localization();

    private final I18NBundle translations;
    private final String languageName;

    private Localization() {
        var languages = new Properties();
        try (var reader = Gdx.files.internal("i18n/languages.properties").reader("UTF-8")) {
            languages.load(reader);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not load i18n/languages.properties", exception);
        }

        String language = SettingsLoader.getInstance().localization.defaultLanguage;
        Locale locale = new Locale.Builder().setLanguageTag(language).build();
        languageName = languages.getProperty(locale.toLanguageTag());
        if (languageName == null || languageName.isBlank()) {
            throw new IllegalArgumentException("Missing name for language " + language + " in i18n/languages.properties");
        }

        translations = I18NBundle.createBundle(Gdx.files.internal("i18n/localize"), locale);
        if (!locale.equals(translations.getLocale())) {
            throw new IllegalStateException("Missing translation bundle for language " + language);
        }
    }

    public static Localization getInstance() {
        return INSTANCE;
    }

    public String get(String key) {
        return translations.get(key);
    }

    public String languageName() {
        return languageName;
    }
}
