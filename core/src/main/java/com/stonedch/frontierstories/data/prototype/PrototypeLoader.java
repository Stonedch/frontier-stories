package com.stonedch.frontierstories.data.prototype;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.BiFunction;

final class PrototypeLoader {
    private PrototypeLoader() {}

    static <T extends NewGameOption> List<T> loadOptions(String file, OptionFactory<T> create) {
        var options = load(file, (id, value) -> {
            boolean enabled = value.getBoolean("enabled");
            boolean defaultSelection = value.getBoolean("default", false);
            if (defaultSelection && !enabled) {
                throw new IllegalArgumentException("Default option must be enabled in " + file + ": " + id);
            }
            return create.create(id, enabled, defaultSelection, value.getString("name"), value.getString("description"),
                value);
        });
        if (options.stream().filter(NewGameOption::defaultSelection).count() > 1) {
            throw new IllegalArgumentException("Only one option can be marked as default in " + file);
        }
        return options;
    }

    @FunctionalInterface
    interface OptionFactory<T> {
        T create(String id, boolean enabled, boolean defaultSelection, String name, String description, JsonValue value);
    }

    static <T> List<T> load(String file, BiFunction<String, JsonValue, T> read) {
        String path = "data/prototypes/" + file;
        var values = new JsonReader().parse(Gdx.files.classpath(path));
        if (!values.isArray()) {
            throw new IllegalArgumentException("Expected a prototype array in " + path);
        }

        var ids = new HashSet<String>();
        var prototypes = new ArrayList<T>(values.size);
        for (var value : values) {
            String id = value.getString("id", "");
            if (id.isBlank() || !ids.add(id)) {
                throw new IllegalArgumentException("Missing or duplicate prototype ID in " + path + ": " + id);
            }
            prototypes.add(read.apply(id, value));
        }
        return List.copyOf(prototypes);
    }
}
