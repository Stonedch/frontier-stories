package frontierstories.client.config;

import frontierstories.common.config.GameClockSettings;

import java.util.List;

public record DeveloperSettings(List<Float> speeds, float minZoom, float maxZoom) {
    public static DeveloperSettings defaults() {
        var camera = new CameraSettings();
        return new DeveloperSettings(new GameClockSettings().speeds, camera.minZoom(), camera.maxZoom());
    }

    public DeveloperSettings {
        speeds = speeds.stream().sorted().toList();
        if (speeds.size() < 2 || speeds.getFirst() != 0f || speeds.stream().distinct().count() != speeds.size()
                || speeds.stream().anyMatch(value -> !Float.isFinite(value) || Float.compare(value, 0f) < 0)) {
            throw new IllegalArgumentException("Enter at least one speed. Use distinct positive values.");
        }
        if (!(minZoom >= Float.MIN_NORMAL && minZoom <= maxZoom && Float.isFinite(maxZoom))) {
            throw new IllegalArgumentException("Zoom limits must be positive, with minimum <= maximum.");
        }
    }
}
