package com.stonedch.frontierstories.ui.kit.button;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane.ScrollPaneStyle;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.stonedch.frontierstories.config.palette.PaletteSettings;
import com.stonedch.frontierstories.ui.kit.drawable.FramedDrawable;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;

public final class UiSelectBox<T> extends SelectBox<T> {
    public UiSelectBox(BitmapFont font, PaletteSettings palette, UiDrawables drawables) {
        super(style(font, palette, drawables));
        getSelection().setProgrammaticChangeEvents(false);
        setMaxListCount(7);
    }

    private static SelectBoxStyle style(BitmapFont font, PaletteSettings palette, UiDrawables drawables) {
        var background = new FramedDrawable(drawables, palette.surface, palette.border);
        background.setLeftWidth(12f);
        background.setRightWidth(12f);
        var selection = new FramedDrawable(drawables, palette.accent, palette.accent);
        selection.setLeftWidth(12f);
        selection.setRightWidth(12f);
        selection.setTopHeight(4f);
        selection.setBottomHeight(4f);
        var popup = new FramedDrawable(drawables, palette.background, palette.border);
        var scroll = new ScrollPaneStyle();
        scroll.background = popup;
        scroll.vScrollKnob = new FramedDrawable(drawables, palette.border, palette.border);
        scroll.vScrollKnob.setMinWidth(6f);
        scroll.vScrollKnob.setMinHeight(16f);
        var list = new ListStyle(font, new Color(palette.accentText), new Color(palette.text), selection);
        var style = new SelectBoxStyle(font, new Color(palette.text), background, scroll, list);
        style.overFontColor = new Color(palette.accent);
        return style;
    }
}
