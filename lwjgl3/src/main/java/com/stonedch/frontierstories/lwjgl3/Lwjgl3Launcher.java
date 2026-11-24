package com.stonedch.frontierstories.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.stonedch.frontierstories.FrontierStories;
import com.stonedch.frontierstories.config.SettingsLoader;

public final class Lwjgl3Launcher {
    public static void main(String[] args) {
        var display = SettingsLoader.getInstance().display;
        var configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle(display.windowTitle);
        configuration.setWindowedMode(display.windowWidth, display.windowHeight);
        configuration.useVsync(display.vsync);
        configuration.disableAudio(!display.audioEnabled);

        new Lwjgl3Application(new FrontierStories(), configuration);
    }
}
