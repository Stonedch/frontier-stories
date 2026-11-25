package com.stonedch.frontierstories.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.stonedch.frontierstories.config.display.DisplaySettings;
import com.stonedch.frontierstories.render.font.UiFonts;

final class LoadingOverlay implements Disposable {
    private static final Color BACKGROUND = new Color(0.039f, 0.047f, 0.063f, 1f);
    private static final Color TRACK = new Color(0.09f, 0.11f, 0.13f, 1f);
    private static final Color FILL = new Color(0.37f, 0.51f, 0.43f, 1f);
    private static final Color STATUS = new Color(0.82f, 0.84f, 0.85f, 1f);
    private static final Color PERCENT = new Color(0.64f, 0.79f, 0.70f, 1f);

    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFontCache titleText;
    private final BitmapFontCache statusText;
    private final Texture stars = new Texture(Gdx.files.internal("sprites/backgrounds/space/space.png"));
    private final Texture pixel;
    private final ExtendViewport viewport;
    private final String title;

    LoadingOverlay(DisplaySettings display, UiFonts fonts) {
        viewport = new ExtendViewport(display.viewportWidth, display.viewportHeight);
        title = display.windowTitle;
        titleText = fonts.secondary().newFontCache();
        statusText = fonts.primary().newFontCache();
        var pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        pixel = new Texture(pixmap);
        pixmap.dispose();
    }

    void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    void draw(float opacity, float progress, boolean failed) {
        viewport.apply();
        float width = viewport.getWorldWidth();
        float height = viewport.getWorldHeight();
        float margin = Math.min(44f, Math.min(width, height) * 0.1f);
        float barWidth = width * 0.5f - margin;
        float scale = Math.max(width / stars.getWidth(), height / stars.getHeight());
        float starsWidth = stars.getWidth() * scale;
        float starsHeight = stars.getHeight() * scale;

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        rectangle(0f, 0f, width, height, BACKGROUND, opacity);
        batch.setColor(1f, 1f, 1f, opacity * 0.42f);
        batch.draw(stars, (width - starsWidth) * 0.5f, (height - starsHeight) * 0.5f, starsWidth, starsHeight);

        titleText.setColor(1f, 1f, 1f, opacity);
        titleText.setText(title, margin, height - margin);
        titleText.draw(batch);
        statusText.setColor(STATUS.r, STATUS.g, STATUS.b, opacity);
        statusText.setText(failed ? "Could not load scene" : "Loading", margin, margin + 40f);
        statusText.draw(batch);
        if (!failed) {
            statusText.setColor(PERCENT.r, PERCENT.g, PERCENT.b, opacity);
            statusText.setText((int) (progress * 100f) + "%", margin, margin + 40f, barWidth, Align.right, false);
            statusText.draw(batch);
            rectangle(margin, margin, barWidth, 8f, TRACK, opacity);
            rectangle(margin, margin, barWidth * progress, 8f, FILL, opacity);
        }
        batch.end();
    }

    private void rectangle(float x, float y, float width, float height, Color color, float opacity) {
        batch.setColor(color.r, color.g, color.b, opacity);
        batch.draw(pixel, x, y, width, height);
    }

    @Override
    public void dispose() {
        pixel.dispose();
        stars.dispose();
        batch.dispose();
    }
}
