package com.stonedch.frontierstories.ui.kit.text;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.ui.Label;

public class UiLabel extends Label {
    public UiLabel(String text, BitmapFont font, int color) {
        super(text, new LabelStyle(font, new Color(color)));
    }
}
