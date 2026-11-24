package com.stonedch.frontierstories.config;

public record DisplaySettings(String title, int windowWidth, int windowHeight, boolean vsync,
                              boolean audioEnabled, int viewportWidth, int viewportHeight) {
    public static DisplaySettings load() {
        var properties = SettingsProperties.load("/config/display.properties");
        return new DisplaySettings(
            properties.text("window.title"),
            properties.positiveInt("window.width"),
            properties.positiveInt("window.height"),
            properties.flag("window.vsync"),
            properties.flag("window.audio"),
            properties.positiveInt("viewport.width"),
            properties.positiveInt("viewport.height")
        );
    }
}
