package com.stonedch.frontierstories.features.unit.component;

import com.stonedch.frontierstories.config.skills.UnitStatsSettings;
import com.stonedch.frontierstories.ecs.Component;

public final class Spacewalking implements Component {
    private final UnitStatsSettings settings;
    private static final double EXPERIENCE_EPSILON = 0.00001;

    private int level;
    private long experience;
    private double distance;

    public Spacewalking(int startingLevel, UnitStatsSettings settings) {
        this.settings = settings;
        if (startingLevel < 0 || startingLevel > settings.startingLevelLimit()) {
            throw new IllegalArgumentException("Starting spacewalking level must be between 0 and "
                + settings.startingLevelLimit());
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
        return isMaxLevel() ? 0L : (long) Math.ceil(settings.baseExperience * Math.pow(settings.experienceGrowth, level));
    }

    public boolean isMaxLevel() {
        return level >= settings.maxLevel;
    }

    public float speedBonus() {
        return level * settings.spaceWalking.speedPerLevel();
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
        double distancePerExperience = settings.spaceWalking.distancePerExperience();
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
