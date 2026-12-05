package frontierstories.client.config;

import frontierstories.common.config.Settings;

public final class DisplaySettings extends Settings {
    private final float viewportWidth;
    private final float viewportHeight;

    public DisplaySettings() {
        super("/config/display.properties");
        viewportWidth = readFloat("viewport.width", 1f, Float.MAX_VALUE);
        viewportHeight = readFloat("viewport.height", 1f, Float.MAX_VALUE);
    }

    public float viewportWidth() {
        return viewportWidth;
    }

    public float viewportHeight() {
        return viewportHeight;
    }
}
