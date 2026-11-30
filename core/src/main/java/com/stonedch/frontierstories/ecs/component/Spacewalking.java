package com.stonedch.frontierstories.ecs.component;

import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.config.skills.UnitStatsSettings;

public final class Spacewalking implements Component {
    private static final UnitStatsSettings SETTINGS = SettingsLoader.getInstance().unitStats;
    private static final double EXPERIENCE_EPSILON = 0.00001;

    private int level;
    private long experience;
    private double distance;

    public Spacewalking(int startingLevel) {
        if (startingLevel < 0 || startingLevel > SETTINGS.startingLevelLimit()) {
            throw new IllegalArgumentException("Starting spacewalking level must be between 0 and "
                + SETTINGS.startingLevelLimit());
        }
        level = startingLevel;
    }

    public int level() {
        return level;
    }

    public long experience() {
        return experience;
    }

    public long experienceRequired() {
        return isMaxLevel() ? 0L : (long) Math.ceil(SETTINGS.baseExperience * Math.pow(SETTINGS.experienceGrowth, level));
    }

    public boolean isMaxLevel() {
        return level >= SETTINGS.maxLevel;
    }

    public float speedBonus() {
        return level * SETTINGS.spaceWalking.speedPerLevel();
    }

    public void recordTravel(double traveled) {
        if (!isMaxLevel()) {
            distance += traveled;
        }
    }

    public void completeRoute() {
        if (isMaxLevel()) {
            return;
        }
        double distancePerExperience = SETTINGS.spaceWalking.distancePerExperience();
        long earned = (long) (distance / distancePerExperience + EXPERIENCE_EPSILON);
        distance = Math.max(0.0, distance - earned * distancePerExperience);
        experience += Math.min(earned, Long.MAX_VALUE - experience);
        while (!isMaxLevel()) {
            long required = experienceRequired();
            if (experience < required) {
                return;
            }
            experience -= required;
            level++;
        }
        experience = 0;
        distance = 0;
    }
}
