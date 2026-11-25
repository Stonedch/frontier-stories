package com.stonedch.frontierstories.ui.kit.text;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.stonedch.frontierstories.config.palette.PaletteSettings;

public final class UiTitle extends Label {
    public UiTitle(String text, BitmapFont font, PaletteSettings palette) {
        super(text, new LabelStyle(font, new Color(palette.accent)));
    }
}
