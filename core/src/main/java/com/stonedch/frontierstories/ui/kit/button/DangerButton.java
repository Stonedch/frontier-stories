package com.stonedch.frontierstories.ui.kit.button;

import com.stonedch.frontierstories.ui.kit.UiStyle;

public final class DangerButton extends UiButton {
    public DangerButton(UiStyle ui, String text) {
        super(ui, text, dangerStyle(ui));
    }

    private static TextButtonStyle dangerStyle(UiStyle ui) {
        var palette = ui.palette();
        return style(ui.fonts().primary(), palette, ui.drawables(), palette.tint(palette.surface, palette.danger, 0.08f),
            palette.tint(palette.border, palette.danger, 0.45f), palette.danger);
    }
}
