package frontierstories.client.config;

import frontierstories.common.config.Settings;

public final class PostProcessingSettings extends Settings {
    public final float bloomThreshold = readFloat("bloom.threshold", 0, 1);

    public final float bloomIntensity = readBoolean("bloom.enabled") ? readFloat("bloom.intensity", 0, 4) : 0;

    public final float bloomRadius = readFloat("bloom.radius", 0, 64);

    public final float vignetteIntensity = readBoolean("vignette.enabled") ? readFloat("vignette.intensity", 0, 1) : 0;

    public final float vignetteStart = readFloat("vignette.start", 0, 1);

    public final float vignetteEnd = readFloat("vignette.end", Math.nextUp(vignetteStart), 2);

    public final boolean grading = readBoolean("grading.enabled");

    public final float contrast = grading ? readFloat("grading.contrast", 0, 3) : 1;

    public final float saturation = grading ? readFloat("grading.saturation", 0, 3) : 1;

    public final float temperature = grading ? readFloat("grading.temperature", -1, 1) : 0;

    public final float shadowTint = grading ? readFloat("grading.shadowTint", -1, 1) : 0;

    private final boolean ao = readBoolean("ao.enabled");

    public final float aoIntensity = ao ? readFloat("ao.intensity", 0, 1) : 0;

    public final float aoRadius = readFloat("ao.radius", 1, 32);

    public final float contactIntensity = ao ? readFloat("ao.contactIntensity", 0, 1) : 0;

    public final float grainIntensity = readBoolean("grain.enabled") ? readFloat("grain.intensity", 0, 1) : 0;

    public final int grainPixelSize = readInt("grain.pixelSize", 1, 32);

    public final float grainFps = readFloat("grain.fps", 0, 120);

    public PostProcessingSettings() {
        super("/config/postprocessing.properties");
    }

    public boolean enabled() { return bloomIntensity > 0 || vignetteIntensity > 0 || grading || grainIntensity > 0; }
}
