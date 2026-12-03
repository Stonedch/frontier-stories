package com.stonedch.frontierstories.config.ui;

import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

import java.util.Arrays;
import java.util.List;

public final class InterfaceSettings implements SettingsSection {
    private Runnable onChange = () -> {};

    public void onChange(Runnable callback) {
        onChange = java.util.Objects.requireNonNull(callback);
    }

    public final int defaultScalePercent;
    public final List<Integer> scaleOptions;
    private int scalePercent;

    public InterfaceSettings() {
        var config = SettingsProperties.load("/config/interface.properties");
        defaultScalePercent = config.positiveInt("scale.default");
        scaleOptions = Arrays.stream(config.text("scale.options").split(","))
            .map(String::strip).map(Integer::parseInt).distinct().sorted().toList();
        if (!scaleOptions.contains(defaultScalePercent) || scaleOptions.getFirst() <= 0) {
            throw new IllegalArgumentException("Interface scale options must be positive and include the default");
        }
        scalePercent = defaultScalePercent;
    }

    public int scalePercent() {
        return scalePercent;
    }

    public void setScalePercent(int percent) {
        if (!scaleOptions.contains(percent)) {
            throw new IllegalArgumentException("Unsupported interface scale: " + percent);
        }
        if (scalePercent != percent) {
            scalePercent = percent;
            onChange.run();
        }
    }
}
