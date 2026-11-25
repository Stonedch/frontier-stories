package com.stonedch.frontierstories.config;

import com.badlogic.gdx.Input.Keys;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

public final class SettingsProperties {
    private final String path;
    private final Properties properties;

    private SettingsProperties(String path, Properties properties) {
        this.path = path;
        this.properties = properties;
    }

    public static SettingsProperties load(String path) {
        var properties = new Properties();
        try (var input = SettingsProperties.class.getResourceAsStream(path)) {
            if (input == null) {
                throw new IllegalStateException("Missing settings resource " + path);
            }
            properties.load(input);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not load settings resource " + path, exception);
        }
        return new SettingsProperties(path, properties);
    }

    public String text(String key) {
        return properties.getProperty(key);
    }

    public int rgba(String key) {
        String value = properties.getProperty(key, "").strip();
        if (!value.matches("#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?")) {
            throw new IllegalArgumentException(key + " in " + path + " must be #RRGGBB or #RRGGBBAA");
        }
        int color = Integer.parseUnsignedInt(value.substring(1), 16);
        return value.length() == 7 ? (color << 8) | 0xff : color;
    }

    public boolean flag(String key) {
        return Boolean.parseBoolean(text(key));
    }

    public int positiveInt(String key) {
        int value = Integer.parseInt(text(key));
        if (value <= 0) {
            throw new IllegalArgumentException(key + " in " + path + " must be positive");
        }
        return value;
    }

    public float positiveFloat(String key) {
        float value = Float.parseFloat(properties.getProperty(key, ""));
        if (!Float.isFinite(value) || value <= 0) {
            throw new IllegalArgumentException(key + " in " + path + " must be positive and finite");
        }
        return value;
    }

    public List<Integer> keys(String action) {
        return Arrays.stream(properties.getProperty(action, "").split(",", -1))
            .map(String::strip)
            .map(name -> key(name, action))
            .toList();
    }

    private int key(String name, String action) {
        int code = Keys.valueOf(name);
        if (code <= Keys.UNKNOWN) {
            throw new IllegalArgumentException("Invalid key for " + action + " in " + path + ": " + name);
        }
        return code;
    }
}
