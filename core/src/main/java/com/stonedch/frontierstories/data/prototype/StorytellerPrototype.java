package com.stonedch.frontierstories.data.prototype;

import java.util.List;

public record StorytellerPrototype(String id, boolean enabled, boolean defaultSelection, String name, String description)
    implements NewGameOption {
    public static List<StorytellerPrototype> loadAll() {
        return PrototypeLoader.loadOptions("storytellers.json", (id, enabled, defaultSelection, name, description, value) ->
            new StorytellerPrototype(id, enabled, defaultSelection, name, description));
    }
}
