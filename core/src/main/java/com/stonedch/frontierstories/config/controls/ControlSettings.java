package com.stonedch.frontierstories.config.controls;

import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

import java.util.List;

public final class ControlSettings implements SettingsSection {
    public final List<Integer> cameraUp;
    public final List<Integer> cameraLeft;
    public final List<Integer> cameraDown;
    public final List<Integer> cameraRight;
    public final List<Integer> cameraBoost;

    public ControlSettings() {
        var controls = SettingsProperties.load("/config/controls.properties");
        cameraUp = controls.keys("camera.up");
        cameraLeft = controls.keys("camera.left");
        cameraDown = controls.keys("camera.down");
        cameraRight = controls.keys("camera.right");
        cameraBoost = controls.keys("camera.boost");
    }
}
