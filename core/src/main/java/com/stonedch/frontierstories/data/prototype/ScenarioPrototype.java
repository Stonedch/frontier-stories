package com.stonedch.frontierstories.data.prototype;

import java.util.List;

public record ScenarioPrototype(String id, boolean enabled, boolean defaultSelection, String name, String description)
    implements NewGameOption {
    public static List<ScenarioPrototype> loadAll() {
        return PrototypeLoader.loadOptions("scenarios.json", ScenarioPrototype::new);
    }
}
