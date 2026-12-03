package com.stonedch.frontierstories.render.font;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.utils.Disposable;
import com.stonedch.frontierstories.config.fonts.FontSettings;

public final class UiFonts implements Disposable {
    private final BitmapFont primary;
    private final BitmapFont secondary;

    public UiFonts(FontSettings settings) {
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
        secondary.dispose();
        primary.dispose();
    }
}
