package com.stonedch.frontierstories.ui.kit.button;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.stonedch.frontierstories.config.palette.PaletteSettings;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;

public final class PrimaryButton extends UiButton {
    public PrimaryButton(String text, BitmapFont font, PaletteSettings palette, UiDrawables drawables) {
        super(text, primaryStyle(font, palette, drawables));
    }

    private static TextButtonStyle primaryStyle(BitmapFont font, PaletteSettings palette, UiDrawables drawables) {
        var style = style(font, palette, drawables, palette.tint(palette.surface, palette.accent, 0.12f),
            palette.accent, palette.accent);
        style.fontColor = new Color(palette.tint(palette.accent, palette.text, 0.3f));
        return style;
    }
}
