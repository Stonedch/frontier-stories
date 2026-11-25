package com.stonedch.frontierstories.config.loading;

import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

public final class LoadingSettings implements SettingsSection {
    public final float minimumDuration;
    public final float fadeDuration;
    public final float progressDuration;

    public LoadingSettings() {
        var loading = SettingsProperties.load("/config/loading.properties");
        minimumDuration = loading.positiveFloat("minimumDuration");
        fadeDuration = loading.positiveFloat("fadeDuration");
        progressDuration = loading.positiveFloat("progressDuration");
    }
}
