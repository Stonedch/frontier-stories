package com.stonedch.frontierstories.ui.kit.text;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.config.palette.PaletteSettings;

public final class UiText {
    private final BitmapFontCache cache;
    private final Color color;

    public UiText(BitmapFont font, PaletteSettings palette) {
        this(font, palette.text);
    }

    public UiText(BitmapFont font, int color) {
        cache = font.newFontCache();
        this.color = new Color(color);
    }

    public void draw(Batch batch, String text, float x, float y, float opacity) {
        draw(batch, text, x, y, 0f, Align.left, opacity);
    }

    public void draw(Batch batch, String text, float x, float y, float width, int alignment, float opacity) {
        cache.setColor(color.r, color.g, color.b, color.a * opacity);
        cache.setText(text, x, y, width, alignment, false);
        cache.draw(batch);
    }
}
