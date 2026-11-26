package com.stonedch.frontierstories.ui.kit.drawable;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;

import static com.badlogic.gdx.math.Matrix4.M00;
import static com.badlogic.gdx.math.Matrix4.M01;
import static com.badlogic.gdx.math.Matrix4.M03;
import static com.badlogic.gdx.math.Matrix4.M10;
import static com.badlogic.gdx.math.Matrix4.M11;
import static com.badlogic.gdx.math.Matrix4.M13;
import static com.badlogic.gdx.math.Matrix4.M32;

public class FramedDrawable extends BaseDrawable {
    private static final float STROKE = 1f;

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
        if (width <= 0f || height <= 0f) {
            return;
        }
        var grid = PixelGrid.from(batch);
        float left = grid.snapX(x);
        float bottom = grid.snapY(y);
        float right = grid.snapX(x + width);
        float top = grid.snapY(y + height);
        if (right <= left || top <= bottom) {
            return;
        }

        float strokeX = Math.min(grid.strokeX(STROKE), (right - left) * 0.5f);
        float strokeY = Math.min(grid.strokeY(STROKE), (top - bottom) * 0.5f);
        float innerWidth = right - left - 2f * strokeX;
        float innerHeight = top - bottom - 2f * strokeY;
        float alpha = batch.getColor().a;
        if (innerWidth <= 0f || innerHeight <= 0f) {
            drawables.rectangle(batch, left, bottom, right - left, top - bottom, border, alpha);
            return;
        }
        drawInterior(batch, left + strokeX, bottom + strokeY, innerWidth, innerHeight, strokeY, alpha);
        drawables.rectangle(batch, left, bottom, right - left, strokeY, border, alpha);
        drawables.rectangle(batch, left, top - strokeY, right - left, strokeY, border, alpha);
        drawables.rectangle(batch, left, bottom + strokeY, strokeX, innerHeight, border, alpha);
        drawables.rectangle(batch, right - strokeX, bottom + strokeY, strokeX, innerHeight, border, alpha);
    }

    protected void drawInterior(Batch batch, float x, float y, float width, float height, float strokeY, float alpha) {
        drawables.rectangle(batch, x, y, width, height, fill, alpha);
    }

    private record PixelGrid(float scaleX, float scaleY, float originX, float originY) {
        private static final PixelGrid UNSNAPPED = new PixelGrid(0f, 0f, 0f, 0f);

        static PixelGrid from(Batch batch) {
            var projection = batch.getProjectionMatrix().val;
            var transform = batch.getTransformMatrix().val;
            if (projection[M01] != 0f || projection[M10] != 0f || projection[M32] != 0f
                || transform[M01] != 0f || transform[M10] != 0f) {
                return UNSNAPPED;
            }
            // UI viewports cover the entire back buffer, including on HiDPI displays.
            float halfWidth = Gdx.graphics.getBackBufferWidth() * 0.5f;
            float halfHeight = Gdx.graphics.getBackBufferHeight() * 0.5f;
            float scaleX = projection[M00] * transform[M00] * halfWidth;
            float scaleY = projection[M11] * transform[M11] * halfHeight;
            if (scaleX <= 0f || scaleY <= 0f) {
                return UNSNAPPED;
            }
            float originX = (projection[M00] * transform[M03] + projection[M03] + 1f) * halfWidth;
            float originY = (projection[M11] * transform[M13] + projection[M13] + 1f) * halfHeight;
            return new PixelGrid(scaleX, scaleY, originX, originY);
        }

        float snapX(float x) {
            return scaleX == 0f ? x : (Math.round(x * scaleX + originX) - originX) / scaleX;
        }

        float snapY(float y) {
            return scaleY == 0f ? y : (Math.round(y * scaleY + originY) - originY) / scaleY;
        }

        float strokeX(float width) {
            return scaleX == 0f ? width : Math.max(1, Math.round(width * scaleX)) / scaleX;
        }

        float strokeY(float height) {
            return scaleY == 0f ? height : Math.max(1, Math.round(height * scaleY)) / scaleY;
        }
    }
}
