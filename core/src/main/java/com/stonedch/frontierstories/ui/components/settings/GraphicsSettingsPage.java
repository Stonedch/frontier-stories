package com.stonedch.frontierstories.ui.components.settings;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.config.graphics.GraphicsSettings;
import com.stonedch.frontierstories.config.graphics.GraphicsSettings.Options;
import com.stonedch.frontierstories.config.graphics.GraphicsSettings.Resolution;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.button.UiSelectBox;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class GraphicsSettingsPage extends SettingsPage {
    private final GraphicsSettings graphics;
    private final Runnable applyGraphics;
    private final Map<String, UiLabel> labels = new LinkedHashMap<>();
    private final UiSelectBox<String> modeSelect;
    private final UiSelectBox<Resolution> resolutionSelect;
    private final UiSelectBox<String> fpsSelect;
    private final UiButton vsyncButton;

    private boolean fullscreen;
    private Resolution resolution;
    private boolean vsync;
    private int fpsLimit;

    public GraphicsSettingsPage(GraphicsSettings graphics, Runnable onChange, Runnable applyGraphics) {
        this.graphics = graphics;
        this.applyGraphics = applyGraphics;
        top().left();
        defaults().spaceBottom(6f);
        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        var drawables = UiDrawables.getInstance();
        modeSelect = new UiSelectBox<>(font, palette, drawables);
        resolutionSelect = new UiSelectBox<>(font, palette, drawables);
        fpsSelect = new UiSelectBox<>(font, palette, drawables);
        vsyncButton = new UiButton("", font, palette, drawables);
        vsyncButton.pad(0f, 12f, 0f, 12f);
        vsyncButton.getLabel().setAlignment(Align.center);

        addOption("graphics.mode", modeSelect, () -> {
            fullscreen = modeSelect.getSelectedIndex() == 1;
            if (!graphics.resolutions(fullscreen).contains(resolution)) {
                var mode = Gdx.graphics.getDisplayMode();
                resolution = fullscreen ? new Resolution(mode.width, mode.height) : graphics.defaults.resolution();
            }
        }, onChange);
        addOption("graphics.resolution", resolutionSelect, () -> resolution = resolutionSelect.getSelected(), onChange);
        addOption("graphics.vsync", vsyncButton, () -> vsync = !vsync, onChange);
        addOption("graphics.fps", fpsSelect, () -> fpsLimit = frameLimits().get(fpsSelect.getSelectedIndex()), onChange);
    }

    public Options value() {
        return new Options(fullscreen, resolution, vsync, fpsLimit);
    }

    @Override
    public boolean closeOpenSelector() {
        for (var selector : List.of(modeSelect, resolutionSelect, fpsSelect)) {
            if (selector.getList().isTouchable()) {
                selector.hideScrollPane();
                return true;
            }
        }
        return false;
    }

    private void setValue(Options options) {
        fullscreen = options.fullscreen();
        resolution = options.resolution();
        vsync = options.vsync();
        fpsLimit = options.fpsLimit();
        updateLanguage();
    }

    public void updateLanguage() {
        var localization = Localization.getInstance();
        labels.forEach((key, label) -> label.setText(localization.get(key)));
        modeSelect.setItems(localization.get("graphics.windowed"), localization.get("graphics.fullscreen"));
        modeSelect.setSelectedIndex(fullscreen ? 1 : 0);

        var sizes = new ArrayList<>(graphics.resolutions(fullscreen));
        if (!sizes.contains(resolution)) {
            sizes.add(resolution);
        }
        resolutionSelect.setItems(sizes.toArray(Resolution[]::new));
        resolutionSelect.setSelected(resolution);

        var limits = frameLimits();
        fpsSelect.setItems(limits.stream().map(limit -> limit == 0 ? localization.get("graphics.unlimited")
            : Integer.toString(limit)).toArray(String[]::new));
        fpsSelect.setSelectedIndex(limits.indexOf(fpsLimit));

        vsyncButton.setText(localization.get(vsync ? "ui.on" : "ui.off"));
    }

    private void addOption(String key, Actor control, Runnable change, Runnable onChange) {
        var palette = SettingsLoader.getInstance().palette;
        var label = new UiLabel("", UiFonts.getInstance().primary(), palette.text);
        control.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (event.getTarget() == control) {
                    change.run();
                    updateLanguage();
                    onChange.run();
                }
            }
        });
        labels.put(key, label);
        add(label).expandX().left().padRight(12f);
        add(control).fillX().height(34f).row();
    }

    private List<Integer> frameLimits() {
        var limits = new ArrayList<>(GraphicsSettings.FRAME_LIMITS);
        if (!limits.contains(graphics.defaults.fpsLimit())) {
            limits.add(graphics.defaults.fpsLimit());
        }
        if (!limits.contains(fpsLimit)) {
            limits.add(fpsLimit);
        }
        return limits;
    }

    @Override
    public boolean hasChanges() {
        return !value().equals(graphics.current());
    }

    @Override
    public boolean differsFromDefaults() {
        return !value().equals(graphics.defaultsForCurrentMonitor());
    }

    @Override
    public void resetToDefaults() {
        setValue(graphics.defaultsForCurrentMonitor());
    }

    @Override
    public void loadCurrent() {
        setValue(graphics.current());
    }

    @Override
    public void apply() {
        applyGraphics.run();
    }
}
