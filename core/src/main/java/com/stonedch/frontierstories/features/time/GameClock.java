package com.stonedch.frontierstories.features.time;

import com.stonedch.frontierstories.features.time.config.GameClockSettings;

import java.util.List;

public final class GameClock {
    private final GameClockSettings settings;
    private double elapsedSeconds;
    private float speed;
    private float resumeSpeed;

    public GameClock(GameClockSettings settings) {
        this.settings = settings;
        speed = settings.defaultSpeed;
        resumeSpeed = speed;
    }

    public float advance(float delta) {
        float simulationDelta = delta * speed;
        elapsedSeconds += simulationDelta;
        return simulationDelta;
    }

    public double elapsedSeconds() {
        return elapsedSeconds;
    }

    public long elapsedHours() {
        return (long) (elapsedSeconds / settings.secondsPerHour);
    }

    public Date date() {
        long hours = elapsedHours();
        long days = hours / settings.hoursPerDay;
        long seasons = days / settings.daysPerSeason;
        int seasonsPerYear = settings.seasons.size();
        return new Date(settings.startYear + seasons / seasonsPerYear,
            settings.seasons.get((int) (seasons % seasonsPerYear)),
            (int) (days % settings.daysPerSeason) + 1, (int) (hours % settings.hoursPerDay));
    }

    public List<Float> speeds() {
        return settings.speeds;
    }

    public float speed() {
        return speed;
    }

    public boolean setSpeed(float multiplier) {
        if (!speeds().contains(multiplier)) {
            return false;
        }
        speed = multiplier;
        if (multiplier > 0f) {
            resumeSpeed = multiplier;
        }
        return true;
    }

    public boolean togglePause() {
        return setSpeed(speed == 0f ? resumeSpeed : 0f);
    }

    public record Date(long year, String season, int day, int hour) {
    }
}
