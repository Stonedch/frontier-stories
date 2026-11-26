package com.stonedch.frontierstories.ui.kit.text;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.stonedch.frontierstories.config.palette.PaletteSettings;

public final class UiTitle extends UiLabel {
    public UiTitle(String text, BitmapFont font, PaletteSettings palette) {
        super(text, font, palette.accent);
    }
}
