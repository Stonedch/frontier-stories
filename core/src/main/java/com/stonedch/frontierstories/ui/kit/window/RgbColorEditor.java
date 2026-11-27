package com.stonedch.frontierstories.ui.kit.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.drawable.FramedDrawable;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;

import java.util.Locale;
import java.util.function.Consumer;

public final class RgbColorEditor extends FloatingWindow {
    private static final int MAX_CHANNEL = 255;

    private final Color color = new Color();
    private final String titleKey;
    private final Slider red;
    private final Slider green;
    private final Slider blue;
    private boolean loadingColor;

    public RgbColorEditor(String titleKey, String initialColor, Consumer<String> onChange) {
        super("");
        this.titleKey = titleKey;
        setModal(true);
        getContentTable().add(swatch(color)).width(28f).growY().padRight(10f);

        var channels = new Table();
        red = addChannel(channels, "R", 0xe85e5eff);
        green = addChannel(channels, "G", 0x70bd65ff);
        blue = addChannel(channels, "B", 0x6093e8ff);
        getContentTable().add(channels).minWidth(180f).prefWidth(230f).growX();

        var listener = new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!loadingColor) {
                    int rgb = channel(red) << 16 | channel(green) << 8 | channel(blue);
                    Color.rgba8888ToColor(color, rgb << 8 | MAX_CHANNEL);
                    onChange.accept(String.format(Locale.ROOT, "#%06x", rgb));
                }
            }
        };
        red.addListener(listener);
        green.addListener(listener);
        blue.addListener(listener);
        setColor(initialColor);
    }

    @Override
    protected void updateLanguage() {
        getTitleLabel().setText(Localization.getInstance().get(titleKey));
    }

    public static Image swatch(Color color) {
        var palette = SettingsLoader.getInstance().palette;
        var drawables = UiDrawables.getInstance();
        return new Image(new FramedDrawable(drawables, palette.surface, palette.border) {
            @Override
            protected void drawInterior(Batch batch, float x, float y, float width, float height,
                                        float strokeY, float alpha) {
                drawables.rectangle(batch, x, y, width, height, color, alpha);
            }
        });
    }

    private void setColor(String hex) {
        color.set(Color.valueOf(hex));
        loadingColor = true;
        try {
            red.setValue(Math.round(color.r * MAX_CHANNEL));
            green.setValue(Math.round(color.g * MAX_CHANNEL));
            blue.setValue(Math.round(color.b * MAX_CHANNEL));
        } finally {
            loadingColor = false;
        }
    }

    private static Slider addChannel(Table channels, String name, int accent) {
        var palette = SettingsLoader.getInstance().palette;
        var drawables = UiDrawables.getInstance();
        var font = UiFonts.getInstance().primary();
        var track = new FramedDrawable(drawables, palette.border, palette.border);
        track.setMinHeight(4f);
        var knob = new FramedDrawable(drawables, accent, accent);
        knob.setMinSize(12f, 14f);
        var style = new Slider.SliderStyle(track, knob);
        var filled = new FramedDrawable(drawables, accent, accent);
        filled.setMinHeight(4f);
        style.knobBefore = filled;

        var slider = new Slider(0f, MAX_CHANNEL, 1f, false, style);
        var value = new UiLabel("0", font, palette.mutedText);
        value.setAlignment(Align.right);
        slider.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                value.setText(Integer.toString(channel(slider)));
            }
        });
        channels.add(new UiLabel(name, font, accent)).left().padRight(6f);
        channels.add(slider).minWidth(0f).growX().height(24f);
        channels.add(value).width(font.getData().getGlyph('0').xadvance * font.getScaleX() * 3f).padLeft(6f).row();
        return slider;
    }

    private static int channel(Slider slider) {
        return Math.round(slider.getValue());
    }
}
