package frontierstories.common.simulation;

import frontierstories.common.config.GameClockSettings;

import java.util.List;

public final class GameClock {
    private final GameClockSettings settings = new GameClockSettings();

    private double elapsedSeconds = (16 * 60 + 20) * (double) settings.secondsPerHour / 60;

    private float speed = settings.defaultSpeed;

    private float resumeSpeed = speed > 0 ? speed : settings.speeds.stream()
        .filter(value -> value > 0).findFirst().orElseThrow();

    public float advance(float delta) {
        float simulationDelta = delta * speed;
        elapsedSeconds += simulationDelta;
        return simulationDelta;
    }

    float resumeSpeed() { return resumeSpeed; }

    void restore(double elapsed, float speed, float resumeSpeed) {
        setSpeed(savedSpeed(resumeSpeed));
        setSpeed(savedSpeed(speed));
        elapsedSeconds = elapsed;
    }

    private float savedSpeed(float multiplier) {
        return multiplier == 3 || multiplier == 5 ? 4 : multiplier;
    }

    public double elapsedSeconds() {
        return elapsedSeconds;
    }

    public long elapsedMinutes() {
        return (long) (elapsedSeconds * 60 / settings.secondsPerHour);
    }

    public long elapsedHours() {
        return elapsedMinutes() / 60;
    }

    public Date date() {
        long minutes = elapsedMinutes();
        long hours = minutes / 60;
        long days = hours / settings.hoursPerDay;
        long seasons = days / settings.daysPerSeason;
        int count = settings.seasons.size();
        return new Date(settings.startYear + seasons / count, settings.seasons.get((int) (seasons % count)),
            (int) (days % settings.daysPerSeason) + 1, (int) (hours % settings.hoursPerDay), (int) (minutes % 60));
    }

    public List<Float> speeds() {
        return settings.speeds;
    }

    public float speed() {
        return speed;
    }

    public void setSpeed(float multiplier) {
        if (!settings.speeds.contains(multiplier)) {
            throw new IllegalArgumentException("Invalid game speed: " + multiplier);
        }
        speed = multiplier;
        if (speed > 0) resumeSpeed = speed;
    }

    public void togglePause() {
        setSpeed(speed == 0 ? resumeSpeed : 0);
    }

    public record Date(long year, String season, int day, int hour, int minute) { }
}
