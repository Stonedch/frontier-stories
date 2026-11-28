package com.stonedch.frontierstories.ui.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.config.audio.AudioSettings;
import com.stonedch.frontierstories.config.audio.AudioSettings.Volumes;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;

final class AudioSettingsPage extends Table {
    private final VolumeRow master;
    private final VolumeRow music;
    private final VolumeRow ui;

    AudioSettingsPage(Runnable onChange) {
        var palette = SettingsLoader.getInstance().palette;
        var style = new Slider.SliderStyle(
            rectangle(palette.border, 0f, 4f), rectangle(palette.text, 12f, 20f));
        style.knobBefore = rectangle(palette.accent, 0f, 4f);
        style.knobOver = rectangle(palette.accent, 12f, 20f);
        style.knobDown = style.knobOver;
        defaults().spaceBottom(6f);
        master = addVolume("audio.masterVolume", style, onChange);
        music = addVolume("audio.musicVolume", style, onChange);
        ui = addVolume("audio.uiVolume", style, onChange);
    }

    Volumes value() {
        return new Volumes((int) master.slider().getValue(), (int) music.slider().getValue(),
            (int) ui.slider().getValue());
    }

    void setValue(Volumes value) {
        master.slider().setValue(value.master());
        music.slider().setValue(value.music());
        ui.slider().setValue(value.ui());
    }

    void updateLanguage() {
        var localization = Localization.getInstance();
        master.label().setText(localization.get("audio.masterVolume"));
        music.label().setText(localization.get("audio.musicVolume"));
        ui.label().setText(localization.get("audio.uiVolume"));
    }

    private VolumeRow addVolume(String key, Slider.SliderStyle style, Runnable onChange) {
        var font = UiFonts.getInstance().primary();
        var palette = SettingsLoader.getInstance().palette;
        var label = new UiLabel(Localization.getInstance().get(key), font, palette.text);
        var slider = new Slider(0f, AudioSettings.MAX_VOLUME, 1f, false, style);
        slider.setValue(AudioSettings.MAX_VOLUME);
        var percent = new UiLabel(AudioSettings.MAX_VOLUME + "%", font, palette.mutedText);
        slider.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                percent.setText((int) slider.getValue() + "%");
                onChange.run();
            }
        });
        add(label).left().padRight(12f);
        add(slider).growX().minWidth(100f).height(34f).padRight(12f);
        add(percent).minWidth(percent.getPrefWidth()).right().row();
        return new VolumeRow(label, slider);
    }

    private static BaseDrawable rectangle(int rgba, float width, float height) {
        var color = new Color(rgba);
        var drawable = new BaseDrawable() {
            @Override
            public void draw(Batch batch, float x, float y, float width, float height) {
                UiDrawables.getInstance().rectangle(batch, x, y, width, height, color, 1f);
            }
        };
        drawable.setMinSize(width, height);
        return drawable;
    }

    private record VolumeRow(UiLabel label, Slider slider) {
    }
}
