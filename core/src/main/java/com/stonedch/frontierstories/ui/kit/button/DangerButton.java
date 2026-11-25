package com.stonedch.frontierstories.ui.kit.button;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.stonedch.frontierstories.config.palette.PaletteSettings;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;

public final class DangerButton extends UiButton {
    public DangerButton(String text, BitmapFont font, PaletteSettings palette, UiDrawables drawables) {
        super(text, style(font, palette, drawables, palette.tint(palette.surface, palette.danger, 0.08f),
            palette.tint(palette.border, palette.danger, 0.45f), palette.danger));
    }
}
