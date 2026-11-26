package com.stonedch.frontierstories.config.display;

import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

public final class DisplaySettings implements SettingsSection {
    public final String windowTitle;
    public final boolean audioEnabled;
    public final int viewportWidth;
    public final int viewportHeight;

    public DisplaySettings() {
        var display = SettingsProperties.load("/config/display.properties");
        windowTitle = display.text("window.title");
        audioEnabled = display.flag("window.audio");
        viewportWidth = display.positiveInt("viewport.width");
        viewportHeight = display.positiveInt("viewport.height");
    }
}
