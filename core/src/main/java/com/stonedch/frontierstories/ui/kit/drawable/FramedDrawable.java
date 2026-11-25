package com.stonedch.frontierstories.ui.kit.drawable;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;

public final class FramedDrawable extends BaseDrawable {
    private final UiDrawables drawables;
    private final Color fill;
    private final Color border;

    public FramedDrawable(UiDrawables drawables, int fill, int border) {
        this.drawables = drawables;
        this.fill = new Color(fill);
        this.border = new Color(border);
    }

    @Override
    public void draw(Batch batch, float x, float y, float width, float height) {
        float alpha = batch.getColor().a;
        float thickness = Math.min(1f, Math.min(width, height) * 0.5f);
        float innerHeight = height - 2f * thickness;
        drawables.rectangle(batch, x + thickness, y + thickness, width - 2f * thickness, innerHeight, fill, alpha);
        drawables.rectangle(batch, x, y, width, thickness, border, alpha);
        drawables.rectangle(batch, x, y + height - thickness, width, thickness, border, alpha);
        drawables.rectangle(batch, x, y + thickness, thickness, innerHeight, border, alpha);
        drawables.rectangle(batch, x + width - thickness, y + thickness, thickness, innerHeight, border, alpha);
    }
}
