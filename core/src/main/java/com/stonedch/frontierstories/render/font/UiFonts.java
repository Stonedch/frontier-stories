package com.stonedch.frontierstories.render.font;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.utils.Disposable;
import com.stonedch.frontierstories.config.fonts.FontSettings;

public final class UiFonts implements Disposable {
    private static UiFonts instance;

    private final BitmapFont primary;
    private final BitmapFont secondary;

    public static UiFonts initialize(FontSettings settings) {
        if (instance != null) {
            throw new IllegalStateException("UiFonts already initialized");
        }
        instance = new UiFonts(settings);
        return instance;
    }

    public static UiFonts getInstance() {
        if (instance == null) {
            throw new IllegalStateException("UiFonts has not been initialized");
        }
        return instance;
    }

    private UiFonts(FontSettings settings) {
        primary = new BitmapFont(Gdx.files.internal(settings.primary));
        try {
            secondary = new BitmapFont(Gdx.files.internal(settings.secondary));
        } catch (RuntimeException exception) {
            primary.dispose();
            throw exception;
        }
    }

    public BitmapFont primary() {
        return primary;
    }

    public BitmapFont secondary() {
        return secondary;
    }

    @Override
    public void dispose() {
        if (instance != this) {
            return;
        }
        instance = null;
        secondary.dispose();
        primary.dispose();
    }
}
