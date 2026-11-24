package com.stonedch.frontierstories.config;

import com.stonedch.frontierstories.config.camera.CameraSettings;
import com.stonedch.frontierstories.config.controls.ControlSettings;
import com.stonedch.frontierstories.config.display.DisplaySettings;

public final class SettingsLoader {
    private static final SettingsLoader INSTANCE = new SettingsLoader();

    public final DisplaySettings display = new DisplaySettings();
    public final CameraSettings camera = new CameraSettings();
    public final ControlSettings controls = new ControlSettings();

    private SettingsLoader() {
    }

    public static SettingsLoader getInstance() {
        return INSTANCE;
    }
}
