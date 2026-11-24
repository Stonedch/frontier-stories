package com.stonedch.frontierstories.config;

public record CameraSettings(float panSpeed, float boostMultiplier) {
    public static CameraSettings load() {
        var properties = SettingsProperties.load("/config/camera.properties");
        return new CameraSettings(
            properties.positiveFloat("panSpeed"),
            properties.positiveFloat("boostMultiplier")
        );
    }
}
