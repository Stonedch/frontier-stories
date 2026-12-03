package com.stonedch.frontierstories.features.time.config;

import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

public final class GameClockSettings implements SettingsSection {
    public final int startYear;
    public final int hoursPerDay;
    public final int daysPerSeason;
    public final float secondsPerHour;
    public final List<String> seasons;
    public final List<Float> speeds;
    public final float defaultSpeed;

    public GameClockSettings() {
        var clock = SettingsProperties.load("/features/time/gameclock.properties");
        startYear = clock.positiveInt("startYear");
        hoursPerDay = clock.positiveInt("hoursPerDay");
        daysPerSeason = clock.positiveInt("daysPerSeason");
        secondsPerHour = clock.positiveFloat("secondsPerHour");
        seasons = entries(clock, "seasons");
        speeds = entries(clock, "speeds").stream().map(Float::valueOf).toList();
        defaultSpeed = clock.positiveFloat("defaultSpeed");
        if (!speeds.contains(0f) || !speeds.contains(defaultSpeed) || new HashSet<>(speeds).size() != speeds.size()
            || speeds.stream().anyMatch(speed -> !Float.isFinite(speed) || Float.compare(speed, 0f) < 0)) {
            throw new IllegalArgumentException(
                "speeds in /features/time/gameclock.properties must be distinct, finite, nonnegative and include 0 and defaultSpeed");
        }
    }

    private static List<String> entries(SettingsProperties clock, String key) {
        var value = clock.text(key);
        var entries = Arrays.stream((value == null ? "" : value).split(",", -1)).map(String::strip).toList();
        if (entries.stream().anyMatch(String::isEmpty)) {
            throw new IllegalArgumentException(key + " in /features/time/gameclock.properties must contain nonempty entries");
        }
        return entries;
    }
}
