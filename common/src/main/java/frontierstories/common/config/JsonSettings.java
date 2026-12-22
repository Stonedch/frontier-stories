package frontierstories.common.config;

import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

final class JsonSettings {
    private JsonSettings() { }

    static <T> T load(String path, Class<T> type) {
        return load(path, TypeToken.get(type));
    }

    static <T> T load(String path, TypeToken<T> type) {
        var stream = JsonSettings.class.getResourceAsStream(path);
        if (stream == null) throw new IllegalStateException("Missing " + path);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var gson = new GsonBuilder().setStrictness(Strictness.STRICT).create();
            var settings = gson.fromJson(reader, type);
            if (settings == null) throw new IllegalArgumentException("Empty " + path);
            return settings;
        } catch (IOException error) {
            throw new UncheckedIOException("Cannot read " + path, error);
        }
    }
}
