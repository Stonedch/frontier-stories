package com.stonedch.frontierstories.ui.kit.drawable;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.utils.Disposable;

public final class UiDrawables implements Disposable {
    private static UiDrawables instance;

    private final Texture pixel;

    public static UiDrawables initialize() {
        if (instance != null) {
            throw new IllegalStateException("UiDrawables already initialized");
        }
        instance = new UiDrawables();
        return instance;
    }

    public static UiDrawables getInstance() {
        if (instance == null) {
            throw new IllegalStateException("UiDrawables has not been initialized");
        }
        return instance;
    }

    private UiDrawables() {
        var pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        try {
            pixmap.setColor(Color.WHITE);
            pixmap.fill();
            pixel = new Texture(pixmap);
        } finally {
            pixmap.dispose();
        }
    }

    public void rectangle(Batch batch, float x, float y, float width, float height, Color color, float opacity) {
        float previousColor = batch.getPackedColor();
        batch.setColor(color.r, color.g, color.b, color.a * opacity);
        batch.draw(pixel, x, y, width, height);
        batch.setPackedColor(previousColor);
    }

    public void line(Batch batch, float x1, float y1, float x2, float y2, float thickness, Color color, float opacity) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float length = (float) Math.hypot(dx, dy);
        float degrees = (float) Math.toDegrees(Math.atan2(dy, dx));
        float halfThickness = thickness / 2f;
        float previousColor = batch.getPackedColor();
        batch.setColor(color.r, color.g, color.b, color.a * opacity);
        batch.draw(pixel, x1, y1 - halfThickness, 0f, halfThickness, length, thickness,
            1f, 1f, degrees, 0, 0, 1, 1, false, false);
        batch.setPackedColor(previousColor);
    }

    @Override
    public void dispose() {
        if (instance != this) {
            return;
        }
        instance = null;
        pixel.dispose();
    }
}
