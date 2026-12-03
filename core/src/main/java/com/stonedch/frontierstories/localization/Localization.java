package com.stonedch.frontierstories.localization;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.I18NBundle;
import com.stonedch.frontierstories.config.localization.LocalizationSettings;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.Properties;
import java.util.TreeMap;

public final class Localization {
    private Runnable onChange = () -> {};

    public void onChange(Runnable callback) {
        onChange = java.util.Objects.requireNonNull(callback);
    }

    private final FileHandle directory;
    private final Map<String, String> languages;
    private final String defaultLanguage;
    private I18NBundle translations;
    private String language;

    public Localization(FileHandle directory, LocalizationSettings settings) {
        this.directory = directory;
        var entries = new Properties();
        try (var reader = directory.child("languages.properties").reader("UTF-8")) {
            entries.load(reader);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not load i18n/languages.properties", exception);
        }

        var names = new TreeMap<String, String>();
        for (String code : entries.stringPropertyNames()) {
            String name = entries.getProperty(code).strip();
            if (name.isEmpty()) {
                throw new IllegalArgumentException("Missing name for language " + code + " in i18n/languages.properties");
            }
            names.put(code, name);
        }
        languages = Collections.unmodifiableMap(names);
        defaultLanguage = Locale.forLanguageTag(settings.defaultLanguage)
            .toLanguageTag();
        selectLanguage(defaultLanguage);
    }

    public String get(String key) {
        try {
            return translations.get(key);
        } catch (MissingResourceException exception) {
            return key;
        }
    }

    public String languageName() {
        return languages.get(language);
    }

    public String language() {
        return language;
    }

    public String defaultLanguage() {
        return defaultLanguage;
    }

    public Map<String, String> languages() {
        return languages;
    }

    public void selectLanguage(String code) {
        if (code.equals(language)) {
            return;
        }
        if (!languages.containsKey(code)) {
            throw new IllegalArgumentException("Language " + code + " is missing from i18n/languages.properties");
        }
        translations = loadBundle(code);
        language = code;
        onChange.run();
    }

    private I18NBundle loadBundle(String code) {
        Locale locale = new Locale.Builder().setLanguageTag(code).build();
        var bundle = I18NBundle.createBundle(directory.child("localize"), locale);
        if (!locale.equals(bundle.getLocale())) {
            throw new IllegalStateException("Missing translation bundle for language " + code);
        }
        return bundle;
    }
}
