package com.stonedch.frontierstories.ui.kit.progress;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.stonedch.frontierstories.config.palette.PaletteSettings;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;

public final class UiProgressBar {
    private final UiDrawables drawables;
    private final Color track;
    private final Color fill;

    public UiProgressBar(UiDrawables drawables, PaletteSettings palette) {
        this.drawables = drawables;
        track = new Color(palette.tint(palette.surface, palette.accent, 0.1f));
        fill = new Color(palette.accent);
    }

    public void draw(Batch batch, float x, float y, float width, float height, float progress, float opacity) {
        drawables.rectangle(batch, x, y, width, height, track, opacity);
        drawables.rectangle(batch, x, y, width * MathUtils.clamp(progress, 0f, 1f), height, fill, opacity);
    }
}
