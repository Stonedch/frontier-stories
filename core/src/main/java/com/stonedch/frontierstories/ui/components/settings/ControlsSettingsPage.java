package com.stonedch.frontierstories.ui.components.settings;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.FocusListener;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.config.controls.ControlSettings;
import com.stonedch.frontierstories.config.controls.ControlSettings.Action;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;

public final class ControlsSettingsPage extends SettingsPage {
    private final EnumMap<Action, UiLabel> labels = new EnumMap<>(Action.class);
    private final EnumMap<Action, List<UiButton>> buttons = new EnumMap<>(Action.class);
    private final EnumMap<Action, List<Integer>> draft = new EnumMap<>(Action.class);
    private final Runnable onChange;
    private final ControlSettings controls = SettingsLoader.getInstance().controls;
    private UiButton listening;

    public ControlsSettingsPage(Runnable onChange) {
        this.onChange = onChange;
        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        defaults().height(34f).spaceBottom(6f);
        for (var action : Action.values()) {
            var label = new UiLabel("", font, palette.text);
            labels.put(action, label);
            var bindings = new Table();
            bindings.defaults().minWidth(96f).height(34f).space(6f);
            var row = new ArrayList<UiButton>();
            for (int slot = 0; slot < controls.defaults.get(action).size(); slot++) {
                var button = new UiButton("", font, palette, UiDrawables.getInstance());
                button.pad(0f, 8f, 0f, 8f);
                button.getLabel().setAlignment(Align.center);
                bindCapture(button, action, slot);
                bindings.add(button);
                row.add(button);
            }
            buttons.put(action, row);
            add(label).expandX().left().padRight(12f);
            add(bindings).right().row();
        }
    }

    private void bindCapture(UiButton button, Action action, int slot) {
        button.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                listening = button;
                if (!event.getStage().setKeyboardFocus(button)) {
                    listening = null;
                }
                refreshBindings();
            }
        });
        button.addListener(new FocusListener() {
            @Override
            public void keyboardFocusChanged(FocusEvent event, Actor actor, boolean focused) {
                if (!focused && listening == button) {
                    closeOpenSelector();
                }
            }
        });
        button.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (listening != button || keycode == Keys.ESCAPE) {
                    return false;
                }
                if (ControlSettings.isBindable(keycode)) {
                    var keys = new ArrayList<>(draft.get(action));
                    int otherSlot = keys.indexOf(keycode);
                    if (otherSlot >= 0) {
                        if (keys.get(slot) != ControlSettings.UNBOUND || otherSlot != 0) {
                            Collections.swap(keys, slot, otherSlot);
                        }
                    } else {
                        keys.set(slot, keycode);
                    }
                    draft.put(action, List.copyOf(keys));
                    closeOpenSelector();
                    onChange.run();
                }
                return true;
            }
        });
    }

    @Override
    public boolean closeOpenSelector() {
        if (listening == null) {
            return false;
        }
        listening = null;
        refreshBindings();
        return true;
    }

    public void updateLanguage() {
        var localization = Localization.getInstance();
        labels.forEach((action, label) -> label.setText(localization.get("controls." + action.key)));
        refreshBindings();
    }

    private void refreshBindings() {
        for (var action : Action.values()) {
            var keys = draft.get(action);
            var row = buttons.get(action);
            for (int slot = 0; slot < row.size(); slot++) {
                var button = row.get(slot);
                int key = keys.get(slot);
                if (button == listening) {
                    button.setText(Localization.getInstance().get("controls.pressKey"));
                } else {
                    button.setText(key == ControlSettings.UNBOUND ? "-" : Keys.toString(key));
                }
            }
        }
    }

    @Override
    public boolean hasChanges() {
        return !draft.equals(controls.current());
    }

    @Override
    public boolean differsFromDefaults() {
        return !draft.equals(controls.defaults);
    }

    @Override
    public void resetToDefaults() {
        listening = null;
        draft.putAll(controls.defaults);
        refreshBindings();
    }

    @Override
    public void loadCurrent() {
        listening = null;
        draft.putAll(controls.current());
        refreshBindings();
    }

    @Override
    public void apply() {
        closeOpenSelector();
        controls.apply(draft);
    }
}
