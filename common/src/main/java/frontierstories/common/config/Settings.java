package frontierstories.common.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public abstract class Settings {
    private final String path;

    private final Properties properties = new Properties();

    protected Settings(String path) {
        this(path, Map.of());
    }

    protected Settings(String path, Map<String, String> overrides) {
        this.path = path;
        try (var input = getClass().getResourceAsStream(path)) {
            if (input == null) {
                throw new IllegalArgumentException("Settings resource not found: " + path);
            }
            properties.load(input);
            properties.putAll(overrides);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read " + path, exception);
        }
    }

    public final boolean sameValues(Settings other) {
        return getClass() == other.getClass() && properties.equals(other.properties);
    }

    public final Map<String, String> values() {
        var result = new HashMap<String, String>();
        properties.stringPropertyNames().forEach(key -> result.put(key, properties.getProperty(key)));
        return result;
    }

    protected final void setProperty(String key, String value) {
        properties.setProperty(key, value);
    }

    protected final boolean hasProperty(String key) {
        return properties.containsKey(key);
    }

    protected final String readOptionalString(String key) {
        return properties.getProperty(key, "").trim();
    }

    protected final String readString(String key) {
        String value = readOptionalString(key);
        if (value.isEmpty()) {
            throw new IllegalArgumentException("Missing value for " + key + " in " + path);
        }
        return value;
    }

    protected final int readInt(String key, int minimum, int maximum) {
        int value = Integer.parseInt(readString(key));
        if (value < minimum || value > maximum) {
            throw new IllegalArgumentException(key + " in " + path + " must be between " + minimum + " and " + maximum);
        }
        return value;
    }

    protected final boolean readBoolean(String key) {
        String value = readString(key);
        if ("true".equalsIgnoreCase(value)) return true;
        if ("false".equalsIgnoreCase(value)) return false;
        throw new IllegalArgumentException("Invalid boolean for " + key + " in " + path);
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
