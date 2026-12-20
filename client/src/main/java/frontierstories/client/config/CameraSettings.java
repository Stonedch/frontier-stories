package frontierstories.client.config;

import frontierstories.common.config.Settings;

public final class CameraSettings extends Settings {
    private final float panSpeed;

    private final float boostMultiplier;

    private final float minZoom;

    private final float maxZoom;

    private final float initialZoom;

    private final float zoomFactor;

    public CameraSettings() {
        super("/config/camera.properties");
        panSpeed = readFloat("panSpeed", 0f, Float.MAX_VALUE);
        boostMultiplier = readFloat("boostMultiplier", 1f, Float.MAX_VALUE);
        minZoom = readFloat("minZoom", Float.MIN_NORMAL, Float.MAX_VALUE);
        maxZoom = readFloat("maxZoom", minZoom, Float.MAX_VALUE);
        initialZoom = readFloat("initialZoom", minZoom, maxZoom);
        zoomFactor = readFloat("zoomFactor", Math.nextUp(1f), Float.MAX_VALUE);
    }

    public float panSpeed() {
        return panSpeed;
    }

    public float boostMultiplier() {
        return boostMultiplier;
    }

    public float initialZoom() {
        return initialZoom;
    }

    public float minZoom() { return minZoom; }

    public float maxZoom() { return maxZoom; }

    public float adjustZoom(float zoom, float steps, DeveloperSettings limits) {
        double target = steps == 0 ? zoom : zoom * Math.pow(zoomFactor, steps);
        return (float) Math.clamp(target, limits.minZoom(), limits.maxZoom());
    }
}
