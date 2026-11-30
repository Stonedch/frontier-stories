package com.stonedch.frontierstories.ui.kit.text;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.drawable.FramedDrawable;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;

public final class UiTextField extends TextField {
    public UiTextField() {
        super("", fieldStyle());
        setMaxLength(48);
        setProgrammaticChangeEvents(false);
    }

    private static TextFieldStyle fieldStyle() {
        var palette = SettingsLoader.getInstance().palette;
        var drawables = UiDrawables.getInstance();
        var background = new FramedDrawable(drawables, palette.surface, palette.border);
        background.setLeftWidth(8f);
        background.setRightWidth(8f);
        var cursor = new FramedDrawable(drawables, palette.text, palette.text);
        cursor.setMinWidth(2f);
        var selection = new FramedDrawable(drawables, palette.border, palette.border);
        return new TextFieldStyle(UiFonts.getInstance().primary(), new Color(palette.text), cursor, selection, background);
    }
}
