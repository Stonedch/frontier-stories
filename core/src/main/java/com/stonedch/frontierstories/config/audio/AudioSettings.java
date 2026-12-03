package com.stonedch.frontierstories.config.audio;

import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

public final class AudioSettings implements SettingsSection {
    private Runnable onChange = () -> {};

    public void onChange(Runnable callback) {
        onChange = java.util.Objects.requireNonNull(callback);
    }

    public static final int MAX_VOLUME = 100;
    public final boolean enabled;
    public final Volumes defaults;
    public final float trackGain;
    private Volumes current;

    public AudioSettings() {
        var config = SettingsProperties.load("/config/audio.properties");
        enabled = config.flag("enabled");
        defaults = new Volumes(Integer.parseInt(config.text("volume.master.default")),
            Integer.parseInt(config.text("volume.music.default")),
            Integer.parseInt(config.text("volume.ui.default")));
        trackGain = Float.parseFloat(config.text("music.trackGain"));
        if (!Float.isFinite(trackGain) || trackGain < 0f || trackGain > 1f) {
            throw new IllegalArgumentException("music.trackGain in /config/audio.properties must be between 0 and 1");
        }
        current = defaults;
    }

    public Volumes current() {
        return current;
    }

    public void apply(Volumes volumes) {
        if (!current.equals(volumes)) {
            current = volumes;
            onChange.run();
        }
    }

    public record Volumes(int master, int music, int ui) {
        public Volumes {
            if (master < 0 || master > MAX_VOLUME || music < 0 || music > MAX_VOLUME || ui < 0 || ui > MAX_VOLUME) {
                throw new IllegalArgumentException("Volume must be between 0 and " + MAX_VOLUME);
            }
        }

        public float uiGain() {
            return (float) master / MAX_VOLUME * ui / MAX_VOLUME;
        }

        public float musicGain() {
            return (float) master / MAX_VOLUME * music / MAX_VOLUME;
        }
    }
}
