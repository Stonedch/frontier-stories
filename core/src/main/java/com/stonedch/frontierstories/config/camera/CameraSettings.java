package com.stonedch.frontierstories.config.camera;

import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

public final class CameraSettings implements SettingsSection {
    public final float panSpeed;
    public final float boostMultiplier;
    public final float minZoom;
    public final float maxZoom;
    public final float initialZoom;
    public final float zoomFactor;
    public final float viewRadius;

    public CameraSettings() {
        var camera = SettingsProperties.load("/config/camera.properties");
        panSpeed = camera.positiveFloat("panSpeed");
        boostMultiplier = camera.positiveFloat("boostMultiplier");
        minZoom = camera.positiveFloat("minZoom");
        maxZoom = camera.positiveFloat("maxZoom");
        initialZoom = camera.positiveFloat("initialZoom");
        zoomFactor = camera.positiveFloat("zoomFactor");
        viewRadius = camera.positiveFloat("viewRadius");
        if (minZoom > initialZoom || initialZoom > maxZoom || zoomFactor <= 1f) {
            throw new IllegalArgumentException("Camera zoom requires minZoom <= initialZoom <= maxZoom and zoomFactor > 1");
        }
    }
}
