package com.stonedch.frontierstories.config.graphics;

import com.badlogic.gdx.Gdx;
import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

public final class GraphicsSettings implements SettingsSection {
    private Runnable onChange = () -> {};

    public void onChange(Runnable callback) {
        onChange = java.util.Objects.requireNonNull(callback);
    }

    private static final List<Resolution> WINDOW_SIZES = List.of(
        new Resolution(800, 600), new Resolution(1024, 768), new Resolution(1280, 720),
        new Resolution(1366, 768), new Resolution(1600, 900), new Resolution(1920, 1080),
        new Resolution(2560, 1440), new Resolution(3840, 2160));
    public static final List<Integer> FRAME_LIMITS = List.of(30, 60, 120, 0);

    public final Options defaults;
    private Options current;

    public GraphicsSettings() {
        var config = SettingsProperties.load("/config/graphics.properties");
        int fpsLimit = Integer.parseInt(config.text("fpsLimit"));
        if (fpsLimit < 0) {
            throw new IllegalArgumentException("fpsLimit in /config/graphics.properties must be non-negative");
        }
        defaults = new Options(config.flag("fullscreen"),
            new Resolution(config.positiveInt("width"), config.positiveInt("height")),
            config.flag("vsync"), fpsLimit);
        current = defaults;
    }

    public Options current() {
        return current;
    }

    public void confirm(Options options) {
        if (!current.equals(options)) {
            current = options;
            onChange.run();
        }
    }

    public Options defaultsForCurrentMonitor() {
        return forCurrentMonitor(defaults);
    }

    public Options currentForCurrentMonitor() {
        if (!current.fullscreen() && !resolutions(false).contains(current.resolution())) {
            return new Options(false, defaults.resolution(), current.vsync(), current.fpsLimit());
        }
        return forCurrentMonitor(current);
    }

    private Options forCurrentMonitor(Options options) {
        if (!options.fullscreen() || resolutions(true).contains(options.resolution())) {
            return options;
        }
        var desktop = Gdx.graphics.getDisplayMode();
        return new Options(true, new Resolution(desktop.width, desktop.height),
            options.vsync(), options.fpsLimit());
    }

    public List<Resolution> resolutions(boolean fullscreen) {
        var graphics = Gdx.graphics;
        var resolutions = new TreeSet<>(Comparator.comparingInt(Resolution::width).thenComparingInt(Resolution::height));
        if (fullscreen) {
            for (var mode : graphics.getDisplayModes(graphics.getMonitor())) {
                resolutions.add(new Resolution(mode.width, mode.height));
            }
            var desktop = graphics.getDisplayMode();
            resolutions.add(new Resolution(desktop.width, desktop.height));
        } else {
            var desktop = graphics.getDisplayMode();
            for (var size : WINDOW_SIZES) {
                if (size.width() <= desktop.width && size.height() <= desktop.height) {
                    resolutions.add(size);
                }
            }
            resolutions.add(defaults.resolution());
        }
        return List.copyOf(resolutions);
    }

    public boolean apply(Options options, boolean changeDisplay) {
        var graphics = Gdx.graphics;
        var size = options.resolution();
        if (changeDisplay) {
            if (options.fullscreen()) {
                var monitor = graphics.getMonitor();
                var desktop = graphics.getDisplayMode(monitor);
                var mode = desktop.width == size.width() && desktop.height == size.height() ? desktop : null;
                if (mode == null) {
                    for (var candidate : graphics.getDisplayModes(monitor)) {
                        if (candidate.width == size.width() && candidate.height == size.height()
                            && (mode == null || candidate.refreshRate > mode.refreshRate)) {
                            mode = candidate;
                        }
                    }
                }
                if (mode == null || !graphics.setFullscreenMode(mode)) {
                    return false;
                }
            } else if (!graphics.setWindowedMode(size.width(), size.height())) {
                return false;
            }
        }
        graphics.setVSync(options.vsync());
        graphics.setForegroundFPS(options.fpsLimit());
        return true;
    }

    public record Resolution(int width, int height) {
        @Override
        public String toString() {
            return width + " × " + height;
        }
    }

    public record Options(boolean fullscreen, Resolution resolution, boolean vsync, int fpsLimit) {
        public boolean changesDisplayFrom(Options previous) {
            return fullscreen != previous.fullscreen || !resolution.equals(previous.resolution);
        }
    }
}
