package com.stonedch.frontierstories.config.display;

import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

public final class DisplaySettings implements SettingsSection {
    public final String windowTitle;
    public final int windowWidth;
    public final int windowHeight;
    public final boolean vsync;
    public final boolean audioEnabled;
    public final int viewportWidth;
    public final int viewportHeight;

    public DisplaySettings() {
        var display = SettingsProperties.load("/config/display.properties");
        windowTitle = display.text("window.title");
        windowWidth = display.positiveInt("window.width");
        windowHeight = display.positiveInt("window.height");
        vsync = display.flag("window.vsync");
        audioEnabled = display.flag("window.audio");
        viewportWidth = display.positiveInt("viewport.width");
        viewportHeight = display.positiveInt("viewport.height");
    }
}
