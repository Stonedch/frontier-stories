package com.stonedch.frontierstories.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.stonedch.frontierstories.FrontierStories;
import com.stonedch.frontierstories.config.CameraSettings;
import com.stonedch.frontierstories.config.ControlSettings;
import com.stonedch.frontierstories.config.DisplaySettings;

public final class Lwjgl3Launcher {
    public static void main(String[] args) {
        var display = DisplaySettings.load();
        var camera = CameraSettings.load();
        var controls = ControlSettings.load();
        var configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle(display.title());
        configuration.setWindowedMode(display.windowWidth(), display.windowHeight());
        configuration.useVsync(display.vsync());
        configuration.disableAudio(!display.audioEnabled());

        new Lwjgl3Application(new FrontierStories(display, camera, controls), configuration);
    }
}
