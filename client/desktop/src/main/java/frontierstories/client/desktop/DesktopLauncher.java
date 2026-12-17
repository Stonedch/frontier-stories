package frontierstories.client.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import frontierstories.client.FrontierStories;
import frontierstories.client.config.UserSettings;

import java.util.Arrays;
import java.util.Comparator;

public class DesktopLauncher {
    public static void main(String[] args) {
        var userSettings = UserSettings.initialize();
        var settings = userSettings.graphics();
        var configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle("Frontier Stories");
        switch (settings.displayMode) {
            case WINDOWED -> configuration.setWindowedMode(settings.width, settings.height);
            case BORDERLESS -> {
                var desktop = Lwjgl3ApplicationConfiguration.getDisplayMode();
                configuration.setDecorated(false);
                configuration.setWindowPosition((desktop.width - settings.width) / 2,
                    (desktop.height - settings.height) / 2);
                configuration.setWindowedMode(settings.width, settings.height);
            }
            case FULLSCREEN -> {
                var mode = Arrays.stream(Lwjgl3ApplicationConfiguration.getDisplayModes())
                    .filter(m -> m.width == settings.width && m.height == settings.height)
                    .max(Comparator.comparingInt(m -> m.refreshRate))
                    .orElseGet(Lwjgl3ApplicationConfiguration::getDisplayMode);
                configuration.setFullscreenMode(mode);
            }
        }
        configuration.useVsync(settings.vsync);
        configuration.setBackBufferConfig(8, 8, 8, 8, 16, 0, 0);
        configuration.setForegroundFPS(settings.fpsLimit);
        var display = new DesktopDisplay(settings);
        configuration.setWindowListener(display);
        new Lwjgl3Application(new FrontierStories(display, userSettings), configuration);
    }
}
