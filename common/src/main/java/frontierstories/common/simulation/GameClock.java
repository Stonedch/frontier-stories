package frontierstories.common.simulation;

import frontierstories.common.config.GameClockSettings;

import java.util.List;

public final class GameClock {
    private final GameClockSettings settings = new GameClockSettings();

    private double elapsedSeconds = (16 * 60 + 20) * (double) settings.secondsPerHour / 60;

    private float speed = settings.defaultSpeed;

    private List<Float> speeds = settings.speeds;

    private float resumeSpeed = speed > 0 ? speed : settings.speeds.stream()
        .filter(value -> value > 0).findFirst().orElseThrow();

    public float advance(float delta) {
        float simulationDelta = delta * speed;
        elapsedSeconds += simulationDelta;
        return simulationDelta;
    }

    float persistentSpeed() { return speed == 0 ? 0 : persistentResumeSpeed(); }

    float persistentResumeSpeed() {
        if (settings.speeds.contains(resumeSpeed)) return resumeSpeed;
        return settings.defaultSpeed > 0 ? settings.defaultSpeed : settings.speeds.stream()
            .filter(value -> value > 0).findFirst().orElseThrow();
    }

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
        return speeds;
    }

    public void setSpeeds(List<Float> values) {
        speeds = List.copyOf(values);
        if (!speeds.contains(resumeSpeed)) {
            resumeSpeed = speeds.stream().filter(value -> value > 0).findFirst().orElseThrow();
        }
        if (speed != 0) speed = resumeSpeed;
    }

    public float speed() {
        return speed;
    }

    public void setSpeed(float multiplier) {
        if (!speeds.contains(multiplier)) {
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
