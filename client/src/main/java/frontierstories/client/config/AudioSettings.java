package frontierstories.client.config;

import frontierstories.common.config.Settings;

public class AudioSettings extends Settings {
    private final boolean enabled;
    private final float musicGain;

    public AudioSettings() {
        super("/config/audio.properties");
        enabled = readBoolean("enabled");
        float master = readFloat("volume.master.default", 0f, 100f) / 100f;
        float music = readFloat("volume.music.default", 0f, 100f) / 100f;
        float track = readFloat("music.trackGain", 0f, 1f);
        musicGain = master * music * track;
    }

    public boolean enabled() {
        return enabled;
    }

    public float musicGain() {
        return musicGain;
    }
}
