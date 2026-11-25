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

    @Override
    public void dispose() {
        if (instance != this) {
            return;
        }
        instance = null;
        pixel.dispose();
    }
}
