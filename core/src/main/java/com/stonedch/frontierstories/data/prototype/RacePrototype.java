package com.stonedch.frontierstories.data.prototype;

import java.util.List;

public record RacePrototype(String id, String name, String portrait, String defaultSkin, String defaultEyes,
                            List<String> skinColors, List<String> eyeColors, List<String> sexes,
                            List<String> firstNames, List<String> lastNames) {
    public RacePrototype {
        skinColors = List.copyOf(skinColors);
        eyeColors = List.copyOf(eyeColors);
        sexes = List.copyOf(sexes);
        firstNames = List.copyOf(firstNames);
        lastNames = List.copyOf(lastNames);
    }

    public static List<RacePrototype> loadAll() {
        var races = PrototypeLoader.load("races.json", (id, value) ->
            new RacePrototype(id, value.getString("name"), value.getString("portrait"),
                value.getString("defaultSkin"), value.getString("defaultEyes"),
                List.of(value.get("skinColors").asStringArray()), List.of(value.get("eyeColors").asStringArray()),
                List.of(value.get("sexes").asStringArray()), List.of(value.get("firstNames").asStringArray()),
                List.of(value.get("lastNames").asStringArray())));
        if (races.isEmpty()) {
            throw new IllegalArgumentException("At least one race prototype is required");
        }
        return races;
    }
}
