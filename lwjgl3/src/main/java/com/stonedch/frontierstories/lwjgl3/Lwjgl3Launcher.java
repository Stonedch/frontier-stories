package com.stonedch.frontierstories.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.stonedch.frontierstories.FrontierStories;
import com.stonedch.frontierstories.config.SettingsLoader;

public final class Lwjgl3Launcher {
    public static void main(String[] args) {
        var settings = SettingsLoader.getInstance();
        var display = settings.display;
        var graphics = settings.graphics.defaults;
        var configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle(display.windowTitle);
        configuration.setWindowedMode(graphics.resolution().width(), graphics.resolution().height());
        configuration.useVsync(graphics.vsync());
        configuration.setForegroundFPS(graphics.fpsLimit());
        configuration.disableAudio(!settings.audio.enabled);

        new Lwjgl3Application(new FrontierStories(), configuration);
    }
}
