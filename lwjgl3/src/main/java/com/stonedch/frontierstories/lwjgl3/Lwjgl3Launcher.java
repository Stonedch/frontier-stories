package com.stonedch.frontierstories.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.stonedch.frontierstories.FrontierStories;
import com.stonedch.frontierstories.GameSettings;

public final class Lwjgl3Launcher {
    public static void main(String[] args) {
        var settings = GameSettings.load();
        var configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle(settings.title());
        configuration.setWindowedMode(settings.windowWidth(), settings.windowHeight());
        configuration.useVsync(settings.vsync());
        configuration.disableAudio(!settings.audioEnabled());

        new Lwjgl3Application(new FrontierStories(settings), configuration);
    }
}
