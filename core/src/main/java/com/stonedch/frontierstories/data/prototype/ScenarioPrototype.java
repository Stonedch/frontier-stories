package com.stonedch.frontierstories.data.prototype;

import java.util.List;

public record ScenarioPrototype(String id, boolean enabled, boolean defaultSelection, String name, String description,
                                int squadSize)
    implements NewGameOption {
    public static List<ScenarioPrototype> loadAll() {
        return PrototypeLoader.loadOptions("scenarios.json", (id, enabled, defaultSelection, name, description, value) ->
            new ScenarioPrototype(id, enabled, defaultSelection, name, description, value.getInt("squadSize", 1)));
    }

    public ScenarioPrototype {
        if (squadSize < 1) {
            throw new IllegalArgumentException("Squad size must be positive: " + id);
        }
    }
}
