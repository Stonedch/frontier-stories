package com.stonedch.frontierstories.ui.kit.button;

import com.badlogic.gdx.graphics.Color;
import com.stonedch.frontierstories.ui.kit.UiStyle;

public final class PrimaryButton extends UiButton {
    public PrimaryButton(UiStyle ui, String text) {
        super(ui, text, primaryStyle(ui));
    }

    private static TextButtonStyle primaryStyle(UiStyle ui) {
        var palette = ui.palette();
        var style = style(ui.fonts().primary(), palette, ui.drawables(), palette.tint(palette.surface, palette.accent, 0.12f),
            palette.accent, palette.accent);
        style.fontColor = new Color(palette.tint(palette.accent, palette.text, 0.3f));
        return style;
    }
}
