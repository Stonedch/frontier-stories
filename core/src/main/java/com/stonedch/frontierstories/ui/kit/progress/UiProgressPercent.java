package com.stonedch.frontierstories.ui.kit.progress;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.config.palette.PaletteSettings;
import com.stonedch.frontierstories.ui.kit.text.UiText;

public final class UiProgressPercent {
    private final UiText text;

    public UiProgressPercent(BitmapFont font, PaletteSettings palette) {
        text = new UiText(font, palette.tint(palette.accent, palette.text, 0.3f));
    }

    public void draw(Batch batch, float progress, float x, float y, float width, float opacity) {
        int percent = (int) (MathUtils.clamp(progress, 0f, 1f) * 100f);
        text.draw(batch, percent + "%", x, y, width, Align.right, opacity);
    }
}
