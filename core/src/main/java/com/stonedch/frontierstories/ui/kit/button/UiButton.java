package com.stonedch.frontierstories.ui.kit.button;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.audio.UserInterfaceAudio;
import com.stonedch.frontierstories.config.palette.PaletteSettings;
import com.stonedch.frontierstories.ui.kit.drawable.FramedDrawable;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;

public class UiButton extends TextButton {
    public UiButton(String text, BitmapFont font, PaletteSettings palette, UiDrawables drawables) {
        this(text, style(font, palette, drawables, palette.surface, palette.border, palette.accent));
    }

    UiButton(String text, TextButtonStyle style) {
        super(text, style);
        UserInterfaceAudio.bind(this);
        padLeft(16f);
        getLabel().setAlignment(Align.left);
    }

    static TextButtonStyle style(BitmapFont font, PaletteSettings palette, UiDrawables drawables,
                                 int fill, int border, int highlight) {
        var style = new TextButtonStyle();
        style.font = font;
        style.fontColor = new Color(palette.text);
        style.downFontColor = new Color(palette.accentText);
        style.up = new FramedDrawable(drawables, fill, border);
        style.over = new FramedDrawable(drawables, palette.tint(fill, highlight, 0.18f),
            palette.tint(border, highlight, 0.65f));
        style.down = new FramedDrawable(drawables, highlight, palette.tint(highlight, palette.text, 0.35f));
        style.disabled = new FramedDrawable(drawables, palette.tint(palette.surface, palette.background, 0.4f),
            palette.tint(palette.border, palette.background, 0.45f));
        style.disabledFontColor = new Color(palette.mutedText);
        return style;
    }
}
