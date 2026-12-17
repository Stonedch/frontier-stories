package frontierstories.common.config;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public final class StatDefinition {
    private record Settings(int initialLevel, int maxLevel, long initialRequiredXp, double xpPerUnit,
                            double xpMultiplier, List<String> affects, List<String> training) {
        private Settings {
            affects = List.copyOf(affects);
            training = List.copyOf(training);
        }
    }

    private record Definitions(Settings groundMovement, Settings spaceMovement) { }

    public static final StatDefinition GROUND;

    public static final StatDefinition SPACE;

    static {
        var definitions = JsonSettings.load("/data/stats.json", Definitions.class);
        GROUND = new StatDefinition("groundMovement", definitions.groundMovement());
        SPACE = new StatDefinition("spaceMovement", definitions.spaceMovement());
    }

    private final Settings settings;

    private final BigDecimal[] requirements;

    private StatDefinition(String name, Settings settings) {
        if (settings == null
                || settings.initialLevel < 0 || settings.initialLevel > settings.maxLevel || settings.maxLevel < 1
                || settings.initialRequiredXp <= 0 || !(settings.xpPerUnit >= 0) || !Double.isFinite(settings.xpPerUnit)
                || !(settings.xpMultiplier >= 1) || !Double.isFinite(settings.xpMultiplier)) {
            throw new IllegalArgumentException("Invalid " + name + " in data/stats.json");
        }
        this.settings = settings;
        requirements = new BigDecimal[settings.maxLevel + 1];
        requirements[0] = BigDecimal.valueOf(settings.initialRequiredXp);
        var multiplier = BigDecimal.valueOf(settings.xpMultiplier);
        for (int level = 1; level < settings.maxLevel; level++) {
            requirements[level] = requirements[level - 1].multiply(multiplier).setScale(0, RoundingMode.HALF_UP);
        }
        requirements[settings.maxLevel] = BigDecimal.ZERO;
    }

    public int initialLevel() { return settings.initialLevel; }

    public int maxLevel() { return settings.maxLevel; }

    public double xpPerUnit() { return settings.xpPerUnit; }

    public List<String> affects() { return settings.affects; }

    public List<String> training() { return settings.training; }

    public BigDecimal requiredXp(int level) { return requirements[level]; }
}
