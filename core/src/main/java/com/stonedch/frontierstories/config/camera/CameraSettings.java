package com.stonedch.frontierstories.config.camera;

import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

public final class CameraSettings implements SettingsSection {
    public final float panSpeed;
    public final float boostMultiplier;

    public CameraSettings() {
        var camera = SettingsProperties.load("/config/camera.properties");
        panSpeed = camera.positiveFloat("panSpeed");
        boostMultiplier = camera.positiveFloat("boostMultiplier");
    }
}
