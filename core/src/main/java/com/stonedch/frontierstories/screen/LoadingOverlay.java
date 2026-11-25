package com.stonedch.frontierstories.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.progress.UiProgressBar;
import com.stonedch.frontierstories.ui.progress.UiProgressPercent;
import com.stonedch.frontierstories.ui.text.UiText;
import com.stonedch.frontierstories.ui.text.UiTitle;

final class LoadingOverlay implements Disposable {
    private final SpriteBatch batch = new SpriteBatch();
    private final UiTitle title;
    private final UiText statusText;
    private final String loadingStatus;
    private final String loadingFailed;
    private final UiProgressPercent progressPercent;
    private final Texture stars = new Texture(Gdx.files.internal("sprites/backgrounds/space/space.png"));
    private final UiDrawables drawables;
    private final UiProgressBar progressBar;
    private final Color background;
    private final ExtendViewport viewport;

    LoadingOverlay() {
        var settings = SettingsLoader.getInstance();
        var translations = Localization.getInstance();
        var display = settings.display;
        var palette = settings.palette;
        var fonts = UiFonts.getInstance();
        drawables = UiDrawables.getInstance();
        progressBar = new UiProgressBar(drawables, palette);
        background = new Color(palette.background);
        viewport = new ExtendViewport(display.viewportWidth, display.viewportHeight);
        title = new UiTitle(display.windowTitle, fonts.secondary(), palette);
        statusText = new UiText(fonts.primary(), palette);
        loadingStatus = translations.get("loading.status");
        loadingFailed = translations.get("loading.failed");
        progressPercent = new UiProgressPercent(fonts.primary(), palette);
    }

    void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    void draw(float opacity, float progress, boolean failed) {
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
        statusText.draw(batch, failed ? loadingFailed : loadingStatus, left, bottom + 40f, opacity);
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
