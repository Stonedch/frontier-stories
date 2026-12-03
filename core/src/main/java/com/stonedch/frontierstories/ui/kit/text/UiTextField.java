package com.stonedch.frontierstories.ui.kit.text;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.stonedch.frontierstories.ui.kit.UiStyle;
import com.stonedch.frontierstories.ui.kit.drawable.FramedDrawable;

public final class UiTextField extends TextField {
    public UiTextField(UiStyle ui) {
        super("", fieldStyle(ui));
        setMaxLength(48);
        setProgrammaticChangeEvents(false);
    }

    private static TextFieldStyle fieldStyle(UiStyle ui) {
        var palette = ui.palette();
        var drawables = ui.drawables();
        var background = new FramedDrawable(drawables, palette.surface, palette.border);
        background.setLeftWidth(8f);
        background.setRightWidth(8f);
        var cursor = new FramedDrawable(drawables, palette.text, palette.text);
        cursor.setMinWidth(2f);
        var selection = new FramedDrawable(drawables, palette.border, palette.border);
        return new TextFieldStyle(ui.fonts().primary(), new Color(palette.text), cursor, selection, background);
    }
}
