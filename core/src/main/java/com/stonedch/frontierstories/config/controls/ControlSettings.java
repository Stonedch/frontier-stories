package com.stonedch.frontierstories.config.controls;

import com.badlogic.gdx.Input.Keys;
import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ControlSettings implements SettingsSection {
    private Runnable onChange = () -> {};

    public void onChange(Runnable callback) {
        onChange = java.util.Objects.requireNonNull(callback);
    }

    public static final int UNBOUND = Keys.UNKNOWN;

    public enum Action {
        CAMERA_UP("camera.up"),
        CAMERA_LEFT("camera.left"),
        CAMERA_DOWN("camera.down"),
        CAMERA_RIGHT("camera.right"),
        CAMERA_BOOST("camera.boost"),
        TIME_PAUSE("time.pause");

        public final String key;

        Action(String key) {
            this.key = key;
        }
    }

    public final Map<Action, List<Integer>> defaults;
    private Map<Action, List<Integer>> current;

    public ControlSettings() {
        var config = SettingsProperties.load("/config/controls.properties");
        var bindings = new EnumMap<Action, List<Integer>>(Action.class);
        for (var action : Action.values()) {
            bindings.put(action, withSecondSlot(config.keys(action.key)));
        }
        defaults = Map.copyOf(bindings);
        current = defaults;
    }

    public Map<Action, List<Integer>> current() {
        return current;
    }

    public void apply(Map<Action, List<Integer>> bindings) {
        var updated = new EnumMap<Action, List<Integer>>(Action.class);
        for (var action : Action.values()) {
            var fallback = defaults.get(action);
            var keys = bindings.get(action);
            var slots = keys == null ? fallback : withSecondSlot(keys);
            boolean valid = slots.size() == fallback.size() && isBindable(slots.getFirst())
                && slots.stream().allMatch(key -> key == UNBOUND || isBindable(key));
            updated.put(action, valid ? List.copyOf(slots) : fallback);
        }
        if (!current.equals(updated)) {
            current = Map.copyOf(updated);
            onChange.run();
        }
    }

    private static List<Integer> withSecondSlot(List<Integer> keys) {
        return keys.size() == 1 ? List.of(keys.getFirst(), UNBOUND) : keys;
    }

    public static boolean isBindable(int key) {
        return key > Keys.UNKNOWN && key <= Keys.MAX_KEYCODE && key != Keys.ESCAPE && Keys.toString(key) != null;
    }
}
