package com.stonedch.frontierstories.config.palette;

import com.badlogic.gdx.graphics.Color;
import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

public final class PaletteSettings implements SettingsSection {
    public final int accent;
    public final int background;
    public final int surface;
    public final int border;
    public final int text;
    public final int mutedText;
    public final int accentText;
    public final int danger;

    public PaletteSettings() {
        var palette = SettingsProperties.load("/config/palette.properties");
        accent = palette.rgba("accent");
        background = palette.rgba("background");
        surface = palette.rgba("surface");
        border = palette.rgba("border");
        text = palette.rgba("text");
        mutedText = palette.rgba("mutedText");
        accentText = palette.rgba("accentText");
        danger = palette.rgba("danger");
    }

    public int tint(int base, int highlight, float amount) {
        return Color.rgba8888(new Color(base).lerp(new Color(highlight), amount));
    }
}
