package frontierstories.common.config;

import com.google.gson.reflect.TypeToken;

import java.util.List;
import java.util.Map;

public final class NeedsSettings {
    public static final Map<String, Need> NEEDS = Map.copyOf(
        JsonSettings.load("/data/needs.json", new TypeToken<Map<String, Need>>() { }));

    static {
        if (NEEDS.keySet().stream().anyMatch(String::isBlank)) throw new IllegalArgumentException("Invalid need id");
    }

    private NeedsSettings() { }

    public record Threshold(double value, double statPenaltyPercent) { }

    public record Need(double gainPerHour, Double recoveryPerHourWhileLying, double maximum, List<Threshold> thresholds) {
        public Need {
            if (!(maximum > 0) || !Double.isFinite(maximum) || !(gainPerHour >= 0) || !Double.isFinite(gainPerHour)
                    || recoveryPerHourWhileLying != null && (!(recoveryPerHourWhileLying >= 0)
                    || !Double.isFinite(recoveryPerHourWhileLying))) {
                throw new IllegalArgumentException("Invalid need in data/needs.json");
            }
            thresholds = thresholds == null ? List.of() : List.copyOf(thresholds);
            double previous = 0;
            for (var threshold : thresholds) {
                if (!(threshold.value > previous && threshold.value <= maximum)
                        || !(threshold.statPenaltyPercent >= 0 && threshold.statPenaltyPercent < 100)) {
                    throw new IllegalArgumentException("Invalid threshold in data/needs.json");
                }
                previous = threshold.value;
            }
        }

        public double rate(boolean lying) {
            return lying && recoveryPerHourWhileLying != null ? -recoveryPerHourWhileLying : gainPerHour;
        }

        public Threshold activeThreshold(double value) {
            for (int i = thresholds.size() - 1; i >= 0; i--) {
                var threshold = thresholds.get(i);
                if (value >= threshold.value) return threshold;
            }
            return null;
        }
    }
}
