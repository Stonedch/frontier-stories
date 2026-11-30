package com.stonedch.frontierstories.config.controls;

import com.badlogic.gdx.Input.Keys;
import com.stonedch.frontierstories.config.SettingsProperties;
import com.stonedch.frontierstories.config.SettingsSection;
import com.stonedch.frontierstories.save.SettingsSave;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ControlSettings implements SettingsSection {
    public enum Action {
        CAMERA_UP("camera.up"),
        CAMERA_LEFT("camera.left"),
        CAMERA_DOWN("camera.down"),
        CAMERA_RIGHT("camera.right"),
        CAMERA_BOOST("camera.boost");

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
            bindings.put(action, config.keys(action.key));
        }
        defaults = Map.copyOf(bindings);
        current = defaults;
    }

    public Map<Action, List<Integer>> current() {
        return current;
    }

    public void apply(Map<Action, List<Integer>> bindings) {
        if (!current.equals(bindings)) {
            var updated = new EnumMap<Action, List<Integer>>(Action.class);
            for (var action : Action.values()) {
                var fallback = defaults.get(action);
                var keys = bindings.get(action);
                boolean valid = keys != null && keys.size() == fallback.size()
                    && keys.stream().allMatch(ControlSettings::isBindable);
                updated.put(action, valid ? List.copyOf(keys) : fallback);
            }
            current = Map.copyOf(updated);
            SettingsSave.settingsChanged();
        }
    }

    public static boolean isBindable(int key) {
        return key > Keys.UNKNOWN && key <= Keys.MAX_KEYCODE && key != Keys.ESCAPE && Keys.toString(key) != null;
    }
}
