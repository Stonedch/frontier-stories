package com.stonedch.frontierstories.data.prototype;

import java.util.List;

public record StorytellerPrototype(String id, boolean enabled, boolean defaultSelection, String name, String description) {
    public static List<StorytellerPrototype> loadAll() {
        var storytellers = PrototypeLoader.load("storytellers.json", (id, value) ->
            new StorytellerPrototype(id, value.getBoolean("enabled"), value.getBoolean("default", false),
                value.getString("name"), value.getString("description")));
        if (storytellers.stream().filter(StorytellerPrototype::defaultSelection).count() > 1) {
            throw new IllegalArgumentException("Only one storyteller can be marked as default");
        }
        return storytellers;
    }

    public StorytellerPrototype {
        if (defaultSelection && !enabled) {
            throw new IllegalArgumentException("Default storyteller must be enabled: " + id);
        }
    }
}
