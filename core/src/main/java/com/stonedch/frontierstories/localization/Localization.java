package com.stonedch.frontierstories.localization;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.I18NBundle;
import com.stonedch.frontierstories.config.SettingsLoader;

public final class Localization {
    private static final I18NBundle INSTANCE = I18NBundle.createBundle(
        Gdx.files.internal("i18n/localize"), SettingsLoader.getInstance().localization.defaultLocale);

    private Localization() {
    }

    public static I18NBundle getInstance() {
        return INSTANCE;
    }
}
