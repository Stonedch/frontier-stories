package com.stonedch.frontierstories.save;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.JsonValue;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.config.audio.AudioSettings.Volumes;
import com.stonedch.frontierstories.config.audio.AudioSettings;
import com.stonedch.frontierstories.config.controls.ControlSettings.Action;
import com.stonedch.frontierstories.config.graphics.GraphicsSettings.Options;
import com.stonedch.frontierstories.config.graphics.GraphicsSettings.Resolution;
import com.stonedch.frontierstories.localization.Localization;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

public final class SettingsSave {
    private static final String NAME = "settings";
    private final SaveStore store;
    private final SettingsLoader settings;
    private final Localization localization;

    public SettingsSave(Path directory, SettingsLoader settings, Localization localization) {
        this.store = new SaveStore(directory);
        this.settings = settings;
        this.localization = localization;
    }

    public boolean load() {
        JsonValue data;
        try {
            data = store.read(NAME);
        } catch (IOException exception) {
            Gdx.app.error("SettingsSave", "Could not read saved settings", exception);
            return false;
        }
        if (data == null) {
            save();
            return false;
        }
        var language = data.get("language");
        if (language != null && language.isString() && localization.languages().containsKey(language.asString())) {
            localization.selectLanguage(language.asString());
        }
        settings.general.setDeveloperMode(readBoolean(data, "developerMode", settings.general.defaultDeveloperMode));

        int scale = readInt(data, "interfaceScale", settings.userInterface.defaultScalePercent, 1, Integer.MAX_VALUE);
        if (settings.userInterface.scaleOptions.contains(scale)) {
            settings.userInterface.setScalePercent(scale);
        }

        var audio = data.get("audio");
        var volumes = settings.audio.defaults;
        settings.audio.apply(new Volumes(readInt(audio, "master", volumes.master(), 0, AudioSettings.MAX_VOLUME),
            readInt(audio, "music", volumes.music(), 0, AudioSettings.MAX_VOLUME),
            readInt(audio, "ui", volumes.ui(), 0, AudioSettings.MAX_VOLUME)));
        settings.controls.apply(readBindings(data.get("controls")));

        var graphics = data.get("graphics");
        var defaults = settings.graphics.defaults;
        var size = new Resolution(readInt(graphics, "width", defaults.resolution().width(), 1, Integer.MAX_VALUE),
            readInt(graphics, "height", defaults.resolution().height(), 1, Integer.MAX_VALUE));
        settings.graphics.confirm(new Options(readBoolean(graphics, "fullscreen", defaults.fullscreen()), size,
            readBoolean(graphics, "vsync", defaults.vsync()),
            readInt(graphics, "fpsLimit", defaults.fpsLimit(), 0, Integer.MAX_VALUE)));
        return graphics != null && graphics.isObject();
    }

    public void enableAutosave() {
        settings.audio.onChange(this::save);
        settings.controls.onChange(this::save);
        settings.general.onChange(this::save);
        settings.graphics.onChange(this::save);
        settings.userInterface.onChange(this::save);
        localization.onChange(this::save);
    }

    public void disableAutosave() {
        Runnable ignore = () -> {};
        settings.audio.onChange(ignore);
        settings.controls.onChange(ignore);
        settings.general.onChange(ignore);
        settings.graphics.onChange(ignore);
        settings.userInterface.onChange(ignore);
        localization.onChange(ignore);
    }

    private void save() {
        var data = new JsonValue(JsonValue.ValueType.object);
        data.addChild("language", new JsonValue(localization.language()));
        data.addChild("developerMode", new JsonValue(settings.general.developerMode()));
        data.addChild("interfaceScale", new JsonValue(settings.userInterface.scalePercent()));

        var volumes = settings.audio.current();
        var audio = new JsonValue(JsonValue.ValueType.object);
        audio.addChild("master", new JsonValue(volumes.master()));
        audio.addChild("music", new JsonValue(volumes.music()));
        audio.addChild("ui", new JsonValue(volumes.ui()));
        data.addChild("audio", audio);

        var controls = new JsonValue(JsonValue.ValueType.object);
        for (var action : Action.values()) {
            var binding = settings.controls.current().get(action);
            if (binding.equals(settings.controls.defaults.get(action))) {
                continue;
            }
            var keys = new JsonValue(JsonValue.ValueType.array);
            for (int key : binding) {
                keys.addChild(new JsonValue(key));
            }
            controls.addChild(action.key, keys);
        }
        data.addChild("controls", controls);

        var options = settings.graphics.current();
        var graphics = new JsonValue(JsonValue.ValueType.object);
        graphics.addChild("fullscreen", new JsonValue(options.fullscreen()));
        graphics.addChild("width", new JsonValue(options.resolution().width()));
        graphics.addChild("height", new JsonValue(options.resolution().height()));
        graphics.addChild("vsync", new JsonValue(options.vsync()));
        graphics.addChild("fpsLimit", new JsonValue(options.fpsLimit()));
        data.addChild("graphics", graphics);

        write(data);
    }

    private void write(JsonValue data) {
        try {
            store.write(NAME, data);
        } catch (IOException exception) {
            Gdx.app.error("SettingsSave", "Could not write saved settings", exception);
        }
    }

    private static EnumMap<Action, List<Integer>> readBindings(JsonValue section) {
        var bindings = new EnumMap<Action, List<Integer>>(Action.class);
        if (section == null || !section.isObject()) {
            return bindings;
        }
        for (var action : Action.values()) {
            var keys = section.get(action.key);
            if (keys != null && keys.isArray()) {
                var values = new ArrayList<Integer>();
                for (var key : keys) {
                    values.add(key.isLong() && key.asLong() == key.asInt() ? key.asInt() : -1);
                }
                bindings.put(action, values);
            }
        }
        return bindings;
    }

    private static int readInt(JsonValue section, String key, int fallback, int min, int max) {
        var value = section == null || !section.isObject() ? null : section.get(key);
        if (value == null || !value.isLong()) {
            return fallback;
        }
        long number = value.asLong();
        return number >= min && number <= max ? (int) number : fallback;
    }

    private static boolean readBoolean(JsonValue section, String key, boolean fallback) {
        var value = section == null || !section.isObject() ? null : section.get(key);
        return value != null && value.isBoolean() ? value.asBoolean() : fallback;
    }
}
