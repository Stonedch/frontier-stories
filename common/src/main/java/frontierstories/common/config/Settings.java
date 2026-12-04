package frontierstories.common.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Properties;

public abstract class Settings {
    private final String path;
    private final Properties properties = new Properties();

    protected Settings(String path) {
        this.path = path;
        try (var input = getClass().getResourceAsStream(path)) {
            if (input == null) {
                throw new IllegalArgumentException("Settings resource not found: " + path);
            }
            properties.load(input);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read " + path, exception);
        }
    }

    protected final boolean readBoolean(String key) {
        return Boolean.parseBoolean(properties.getProperty(key));
    }

    protected final float readFloat(String key, float minimum, float maximum) {
        String text = properties.getProperty(key, "");
        float value;
        try {
            value = Float.parseFloat(text);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid number for " + key + " in " + path, exception);
        }
        if (!Float.isFinite(value) || value < minimum || value > maximum) {
            throw new IllegalArgumentException(key + " in " + path + " must be between " + minimum + " and " + maximum);
        }
        return value;
    }
}
