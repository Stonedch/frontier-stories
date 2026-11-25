package com.stonedch.frontierstories.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.data.background.BackdropData;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.background.SpaceBackdrop;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.button.DangerButton;
import com.stonedch.frontierstories.ui.button.PrimaryButton;
import com.stonedch.frontierstories.ui.button.UiButton;
import com.stonedch.frontierstories.ui.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.text.UiTitle;

public final class MainMenuScreen extends ScreenAdapter {
    private final SpaceBackdrop backdrop;
    private final Stage stage;
    private final Matrix4 backdropProjection = new Matrix4();
    private double animationTime;

    public MainMenuScreen(AssetManager assets, BackdropData data) {
        var settings = SettingsLoader.getInstance();
        var translations = Localization.getInstance();
        var display = settings.display;
        var palette = settings.palette;
        var fonts = UiFonts.getInstance();
        var drawables = UiDrawables.getInstance();
        backdrop = new SpaceBackdrop(assets, data);
        stage = new Stage(new ExtendViewport(display.viewportWidth, display.viewportHeight));
        var title = new UiTitle(display.windowTitle, fonts.secondary(), palette);
        var buttonFont = fonts.primary();

        var controls = new Table();
        controls.defaults().width(226f).height(36f).space(4f);
        controls.add(new PrimaryButton(translations.get("menu.newGame"), buttonFont, palette, drawables)).height(42f).row();
        var resume = new UiButton(translations.get("menu.continue"), buttonFont, palette, drawables);
        resume.setDisabled(true);
        controls.add(resume).row();
        controls.add(new UiButton(translations.get("menu.loadGame"), buttonFont, palette, drawables)).row();
        controls.add(new UiButton(translations.get("menu.settings"), buttonFont, palette, drawables)).padTop(10f).row();
        controls.add(new UiButton(translations.get("menu.guide"), buttonFont, palette, drawables)).row();
        controls.add(new UiButton(translations.get("menu.credits"), buttonFont, palette, drawables)).row();
        controls.add(new DangerButton(translations.get("menu.quit"), buttonFont, palette, drawables));

        var layout = new Table();
        layout.setFillParent(true);
        layout.pad(ScreenLayout.VERTICAL_MARGIN, ScreenLayout.HORIZONTAL_MARGIN,
            ScreenLayout.VERTICAL_MARGIN, ScreenLayout.HORIZONTAL_MARGIN);
        layout.add(title).height(ScreenLayout.TITLE_HEIGHT).colspan(2).expandX().left().row();
        layout.add().expand();
        layout.add(controls).right().row();
        layout.add(new UiButton(translations.get("menu.language"), buttonFont, palette, drawables))
            .width(116f).height(32f).left();
        stage.addActor(layout);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void hide() {
        stage.cancelTouchFocus();
        if (Gdx.input.getInputProcessor() == stage) {
            Gdx.input.setInputProcessor(null);
        }
    }

    @Override
    public void resize(int width, int height) {
        if (width > 0 && height > 0) {
            stage.getViewport().update(width, height, true);
        }
    }

    @Override
    public void render(float delta) {
        var viewport = stage.getViewport();
        viewport.apply();
        float height = viewport.getWorldHeight();
        // The backdrop uses a top-left origin, while Scene2D uses a bottom-left origin.
        backdropProjection.set(viewport.getCamera().combined).translate(0f, height, 0f).scale(1f, -1f, 1f);
        animationTime += delta;
        ScreenUtils.clear(0f, 0f, 0f, 1f);
        backdrop.draw(backdropProjection, viewport.getWorldWidth(), height, 0f, 0f, 1f, animationTime);
        stage.act(delta);
        stage.draw();
    }

    @Override
    public void dispose() {
        stage.dispose();
        backdrop.dispose();
    }
}
