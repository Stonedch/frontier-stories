package com.stonedch.frontierstories.ui.window.settings;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.config.graphics.GraphicsSettings;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.components.settings.AudioSettingsPage;
import com.stonedch.frontierstories.ui.components.settings.ControlsSettingsPage;
import com.stonedch.frontierstories.ui.components.settings.GeneralSettingsPage;
import com.stonedch.frontierstories.ui.components.settings.GraphicsSettingsPage;
import com.stonedch.frontierstories.ui.components.settings.InterfaceSettingsPage;
import com.stonedch.frontierstories.ui.components.settings.SettingsPage;
import com.stonedch.frontierstories.ui.kit.button.PrimaryButton;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.window.ConfirmationWindow;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;

import java.util.LinkedHashMap;
import java.util.Map;

public final class SettingsWindow extends FloatingWindow {
    private static final String GENERAL_TAB = "settings.general";
    private static final String INTERFACE_TAB = "settings.interface";
    private static final String GRAPHICS_TAB = "settings.graphics";
    private static final String AUDIO_TAB = "settings.audio";
    private static final String CONTROLS_TAB = "settings.controls";

    private final Map<String, UiButton> tabs = new LinkedHashMap<>();
    private final AudioSettingsPage audioPage;
    private final DisplaySettingsPreview displayPreview;
    private final GraphicsSettingsPage graphicsPage;
    private final GeneralSettingsPage generalPage;
    private final InterfaceSettingsPage interfacePage;
    private final ControlsSettingsPage controlsPage;
    private final UiButton resetButton;
    private final UiButton applyButton;
    private final Map<String, SettingsPage> pages = new LinkedHashMap<>();
    private SettingsPage activePage;

    public SettingsWindow() {
        super(Localization.getInstance().get("menu.settings"));
        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        var drawables = UiDrawables.getInstance();
        var content = getContentTable();
        var tabBar = new Table();
        tabBar.defaults().growX().uniformX().height(36f).space(4f);
        content.add(tabBar).growX().row();
        var pageCell = content.add((Table) null).grow().minHeight(220f).prefWidth(560f).padTop(12f);
        content.row();
        var actions = new Table();
        actions.defaults().uniformX().fillX().minWidth(110f).height(36f).space(8f);
        resetButton = new UiButton("", font, palette, drawables);
        applyButton = new PrimaryButton("", font, palette, drawables);
        for (var button : new UiButton[]{resetButton, applyButton}) {
            button.pad(0f, 12f, 0f, 12f);
            button.getLabel().setAlignment(Align.center);
            button.setDisabled(true);
            actions.add(button);
        }
        content.add(actions).right().padTop(12f);
        var selection = new ButtonGroup<UiButton>();

        generalPage = new GeneralSettingsPage(this::updateControls);
        audioPage = new AudioSettingsPage(this::updateControls);
        GraphicsSettings graphics = SettingsLoader.getInstance().graphics;
        displayPreview = new DisplaySettingsPreview(graphics);
        graphicsPage = new GraphicsSettingsPage(graphics, this::updateControls, this::applyGraphics);
        interfacePage = new InterfaceSettingsPage(SettingsLoader.getInstance().userInterface, this::updateControls);
        pages.put(GENERAL_TAB, generalPage);
        pages.put(INTERFACE_TAB, interfacePage);
        pages.put(GRAPHICS_TAB, graphicsPage);
        pages.put(AUDIO_TAB, audioPage);
        controlsPage = new ControlsSettingsPage(this::updateControls);
        pages.put(CONTROLS_TAB, controlsPage);
        pages.values().forEach(SettingsPage::loadCurrent);

        resetButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (activePage != null) {
                    activePage.resetToDefaults();
                    updateControls();
                }
            }
        });
        applyButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (activePage != null) {
                    activePage.apply();
                    updateControls();
                }
            }
        });

        for (var entry : pages.entrySet()) {
            var page = entry.getValue();
            var tab = new UiButton("", font, palette, drawables);
            tab.pad(0f, 10f, 0f, 10f);
            tab.getLabel().setAlignment(Align.center);
            tab.getLabel().setEllipsis(true);
            styleSelection(tab);

            page.top().left();
            tab.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (tab.isChecked()) {
                        if (activePage != null && activePage != page) {
                            activePage.closeOpenSelector();
                        }
                        pageCell.setActor(page);
                        activePage = page;
                        updateControls();
                    }
                }
            });
            selection.add(tab);
            tabs.put(entry.getKey(), tab);
            tabBar.add(tab);
        }
        refreshLanguage();
    }

    @Override
    public void open(Stage stage) {
        if (getStage() != stage) {
            pages.values().forEach(SettingsPage::loadCurrent);
            updateControls();
        }
        super.open(stage);
    }

    @Override
    protected void requestClose() {
        if (activePage != null && activePage.closeOpenSelector()) {
            return;
        }
        if (pages.values().stream().noneMatch(SettingsPage::hasChanges)) {
            super.requestClose();
            return;
        }
        var localization = Localization.getInstance();
        new ConfirmationWindow(localization.get("settings.unappliedTitle"), localization.get("settings.unappliedPrompt"),
            localization.get("settings.discard"), () -> hide(null)).open(getStage());
    }

    @Override
    protected void updateLanguage() {
        var localization = Localization.getInstance();
        getTitleLabel().setText(localization.get("menu.settings"));
        tabs.forEach((key, tab) -> tab.setText(localization.get(key)));
        resetButton.setText(localization.get("settings.reset"));
        applyButton.setText(localization.get("settings.apply"));
        generalPage.updateLanguage();
        interfacePage.updateLanguage(getStage() != null);
        graphicsPage.updateLanguage();
        audioPage.updateLanguage();
        controlsPage.updateLanguage();
        updateControls();
    }

    private void updateControls() {
        resetButton.setDisabled(activePage == null || !activePage.differsFromDefaults());
        applyButton.setDisabled(activePage == null || !activePage.hasChanges());
    }

    private void applyGraphics() {
        displayPreview.apply(graphicsPage.value(), getStage(), () -> {
            graphicsPage.loadCurrent();
            updateControls();
        });
    }

    private static void styleSelection(UiButton button) {
        var style = button.getStyle();
        style.checked = style.down;
        style.checkedOver = style.checked;
        style.checkedFontColor = style.downFontColor;
        style.checkedOverFontColor = style.checkedFontColor;
    }
}
