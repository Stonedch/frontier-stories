package com.stonedch.frontierstories.config.skills;

import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

public final class UnitStatsSettings implements SettingsSection {
    public final int startingPoints;
    public final int maxLevel;
    public final int baseExperience;
    public final double experienceGrowth;
    public final SpaceWalking spaceWalking;

    public UnitStatsSettings() {
        var config = SettingsProperties.load("/config/unit-stats.properties");
        startingPoints = Integer.parseInt(config.text("startingPoints"));
        maxLevel = config.positiveInt("maxLevel");
        baseExperience = config.positiveInt("baseExperience");
        experienceGrowth = Double.parseDouble(config.text("experienceGrowth"));
        if (startingPoints < 0) {
            throw new IllegalArgumentException("startingPoints in /config/unit-stats.properties must be nonnegative");
        }
        if (!Double.isFinite(experienceGrowth) || experienceGrowth <= 1.0) {
            throw new IllegalArgumentException(
                "experienceGrowth in /config/unit-stats.properties must be finite and greater than 1");
        }
        spaceWalking = new SpaceWalking(config.positiveFloat("spaceWalking.baseSpeed"),
            config.positiveFloat("spaceWalking.distancePerExperience"),
            config.positiveFloat("spaceWalking.speedPerLevel"));
    }

    public int startingLevelLimit() {
        return Math.min(startingPoints, maxLevel);
    }

    public record SpaceWalking(float baseSpeed, float distancePerExperience, float speedPerLevel) {
    }
}
