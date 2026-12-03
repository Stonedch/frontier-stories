package com.stonedch.frontierstories.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.ui.kit.UiStyle;
import com.stonedch.frontierstories.ui.kit.UiViewport;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.progress.UiProgressBar;
import com.stonedch.frontierstories.ui.kit.progress.UiProgressPercent;
import com.stonedch.frontierstories.ui.kit.text.UiText;
import com.stonedch.frontierstories.ui.kit.text.UiTitle;

final class LoadingOverlay implements Disposable {
    private final SpriteBatch batch;
    private final UiTitle title;
    private final UiText statusText;
    private final Localization translations;
    private final UiProgressPercent progressPercent;
    private final Texture stars;
    private final UiDrawables drawables;
    private final UiProgressBar progressBar;
    private final Color background;
    private final UiViewport viewport;

    LoadingOverlay(SettingsLoader settings, UiStyle ui, Localization translations) {
        this.translations = translations;
        var display = settings.display;
        var palette = ui.palette();
        var fonts = ui.fonts();
        drawables = ui.drawables();
        progressBar = new UiProgressBar(drawables, palette);
        background = new Color(palette.background);
        viewport = new UiViewport(display.viewportWidth, display.viewportHeight, settings.userInterface);
        title = new UiTitle(display.windowTitle, fonts.secondary(), palette);
        statusText = new UiText(fonts.primary(), palette);
        progressPercent = new UiProgressPercent(fonts.primary(), palette);
        batch = new SpriteBatch();
        try {
            stars = new Texture(Gdx.files.internal("sprites/backgrounds/space/space.png"));
        } catch (RuntimeException exception) {
            batch.dispose();
            throw exception;
        }
    }

    void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    void draw(float opacity, float progress, boolean failed) {
        viewport.refreshScale();
        viewport.apply();
        float width = viewport.getWorldWidth();
        float height = viewport.getWorldHeight();
        float left = ScreenLayout.HORIZONTAL_MARGIN;
        float bottom = ScreenLayout.VERTICAL_MARGIN;
        float barWidth = Math.max(0f, width * 0.5f - left);
        float scale = Math.max(width / stars.getWidth(), height / stars.getHeight());
        float starsWidth = stars.getWidth() * scale;
        float starsHeight = stars.getHeight() * scale;

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        drawables.rectangle(batch, 0f, 0f, width, height, background, opacity);
        batch.setColor(1f, 1f, 1f, opacity * 0.42f);
        batch.draw(stars, (width - starsWidth) * 0.5f, (height - starsHeight) * 0.5f, starsWidth, starsHeight);

        title.setBounds(left, height - ScreenLayout.VERTICAL_MARGIN - ScreenLayout.TITLE_HEIGHT,
            title.getPrefWidth(), ScreenLayout.TITLE_HEIGHT);
        title.draw(batch, opacity);
        statusText.draw(batch, translations.get(failed ? "loading.failed" : "loading.status"),
            left, bottom + 40f, opacity);
        if (!failed) {
            progressPercent.draw(batch, progress, left, bottom + 40f, barWidth, opacity);
            progressBar.draw(batch, left, bottom, barWidth, 8f, progress, opacity);
        }
        batch.end();
    }

    @Override
    public void dispose() {
        stars.dispose();
        batch.dispose();
    }
}
