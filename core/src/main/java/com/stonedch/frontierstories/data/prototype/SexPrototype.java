package com.stonedch.frontierstories.data.prototype;

import java.util.List;

public record SexPrototype(String id, String name) {
    public static List<SexPrototype> loadAll() {
        return PrototypeLoader.load("sexes.json", (id, value) ->
            new SexPrototype(id, value.getString("name")));
    }
}
