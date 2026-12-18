package frontierstories.client.config;

import frontierstories.client.input.InputAction;
import frontierstories.client.input.InputBinding;
import frontierstories.client.input.InputBindingParser;
import frontierstories.common.config.Settings;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class ControlSettings extends Settings {
    public ControlSettings() {
        this(Map.of());
    }

    private final Map<String, List<InputBinding>> bindings = new HashMap<>();

    public ControlSettings(Map<String, String> overrides) {
        super("/config/controls.properties", migrateSpeedBindings(overrides));
        values().forEach((property, value) -> {
            if (!value.isBlank()) {
                bindings.put(property, Arrays.stream(value.split(",", -1))
                    .map(token -> InputBindingParser.parse(property, token)).distinct().toList());
            }
        });
    }

    private static Map<String, String> migrateSpeedBindings(Map<String, String> overrides) {
        var values = new HashMap<>(overrides);
        var previous = values.remove("time.speed3");
        if (previous != null) values.putIfAbsent("time.speed4", previous);
        values.remove("time.speed5");
        return values;
    }

    public ControlSettings(ControlSettings source) {
        super("/config/controls.properties", source.values());
        bindings.putAll(source.bindings);
    }

    public List<InputBinding> bindings(InputAction action) {
        return bindings.getOrDefault(action.id().path(), List.of());
    }

    public void setBindings(InputAction action, List<InputBinding> values) {
        String property = action.id().path();
        bindings.put(property, List.copyOf(values));
        setProperty(property, values.stream().map(InputBinding::token).collect(Collectors.joining(", ")));
    }
}
