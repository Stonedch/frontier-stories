package com.stonedch.frontierstories.config;

import java.util.List;

public record ControlSettings(List<Integer> cameraUp, List<Integer> cameraLeft,
                              List<Integer> cameraDown, List<Integer> cameraRight, List<Integer> cameraBoost) {
    public static ControlSettings load() {
        var properties = SettingsProperties.load("/config/controls.properties");
        return new ControlSettings(
            properties.keys("camera.up"),
            properties.keys("camera.left"),
            properties.keys("camera.down"),
            properties.keys("camera.right"),
            properties.keys("camera.boost")
        );
    }
}
