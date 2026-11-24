package com.stonedch.frontierstories;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Properties;

public record GameSettings(String title, int windowWidth, int windowHeight, boolean vsync,
                           boolean audioEnabled, int viewportWidth, int viewportHeight) {
    public static GameSettings load() {
        var properties = new Properties();
        try (var input = GameSettings.class.getResourceAsStream("/game.properties")) {
            if (input == null) {
                throw new IllegalStateException("Missing game.properties");
            }
            properties.load(input);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not load game.properties", exception);
        }
        return new GameSettings(
            properties.getProperty("window.title"),
            size(properties, "window.width"),
            size(properties, "window.height"),
            Boolean.parseBoolean(properties.getProperty("window.vsync")),
            Boolean.parseBoolean(properties.getProperty("window.audio")),
            size(properties, "viewport.width"),
            size(properties, "viewport.height")
        );
    }

    private static int size(Properties properties, String key) {
        int value = Integer.parseInt(properties.getProperty(key));
        if (value <= 0) {
            throw new IllegalArgumentException(key + " must be positive");
        }
        return value;
    }
}
