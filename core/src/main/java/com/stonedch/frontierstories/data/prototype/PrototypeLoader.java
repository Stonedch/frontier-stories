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
