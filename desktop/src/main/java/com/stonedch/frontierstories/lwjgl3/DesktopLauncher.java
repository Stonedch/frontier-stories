package com.stonedch.frontierstories.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.stonedch.frontierstories.FrontierStories;

public final class DesktopLauncher {
    public static void main(String[] args) {
        var configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle("Frontier Stories");
        configuration.setWindowedMode(1280, 720);
        configuration.useVsync(true);
        configuration.disableAudio(true);

        new Lwjgl3Application(new FrontierStories(), configuration);
    }
}
