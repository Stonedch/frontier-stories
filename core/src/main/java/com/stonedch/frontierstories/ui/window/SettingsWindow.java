package com.stonedch.frontierstories.ui.window;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.TimeUtils;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.config.audio.AudioSettings;
import com.stonedch.frontierstories.config.general.GeneralSettings;
import com.stonedch.frontierstories.config.graphics.GraphicsSettings;
import com.stonedch.frontierstories.config.graphics.GraphicsSettings.Options;
import com.stonedch.frontierstories.config.graphics.GraphicsSettings.Resolution;
import com.stonedch.frontierstories.config.ui.InterfaceSettings;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.PrimaryButton;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.button.UiSelectBox;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;
import com.stonedch.frontierstories.ui.kit.window.ConfirmationWindow;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SettingsWindow extends FloatingWindow {
    private static final String GENERAL_TAB = "settings.general";
    private static final String INTERFACE_TAB = "settings.interface";
    private static final String GRAPHICS_TAB = "settings.graphics";
    private static final String AUDIO_TAB = "settings.audio";
    private static final long DISPLAY_PREVIEW_MILLIS = 15_000L;

    private final Map<String, UiButton> tabs = new LinkedHashMap<>();
    private final AudioSettings audio = SettingsLoader.getInstance().audio;
    private final AudioSettingsPage audioPage;
    private final GeneralSettings general = SettingsLoader.getInstance().general;
    private final GraphicsSettings graphics = SettingsLoader.getInstance().graphics;
    private final InterfaceSettings userInterface = SettingsLoader.getInstance().userInterface;
    private final GraphicsSettingsPage graphicsPage;
    private final List<String> languageCodes;
    private final UiLabel languageLabel;
    private final UiSelectBox<String> languageSelect;
    private final UiLabel scaleLabel;
    private final UiSelectBox<String> scaleSelect;
    private final UiLabel developerModeLabel;
    private final UiButton developerMode;
    private final UiButton resetButton;
    private final UiButton applyButton;
    private String activeTab;
    private String appliedLanguage;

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

        developerModeLabel = new UiLabel("", font, palette.text);
        developerMode = new UiButton("", font, palette, drawables);
        developerMode.pad(0f, 12f, 0f, 12f);
        developerMode.getLabel().setAlignment(Align.center);
        styleSelection(developerMode);
        developerMode.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                updateControls();
            }
        });
        audioPage = new AudioSettingsPage(this::updateControls);
        audioPage.setValue(audio.current());
        graphicsPage = new GraphicsSettingsPage(graphics, this::updateControls);
        graphicsPage.setValue(graphics.current());
        var localization = Localization.getInstance();
        languageCodes = List.copyOf(localization.languages().keySet());
        languageLabel = new UiLabel("", font, palette.text);
        languageSelect = new UiSelectBox<>(font, palette, drawables);
        languageSelect.setItems(localization.languages().values().toArray(String[]::new));
        appliedLanguage = localization.language();
        selectLanguage(appliedLanguage);
        scaleLabel = new UiLabel("", font, palette.text);
        scaleSelect = new UiSelectBox<>(font, palette, drawables);
        scaleSelect.setItems(userInterface.scaleOptions.stream().map(percent -> percent + "%").toArray(String[]::new));
        selectScale(userInterface.scalePercent());
        for (var selector : List.of(languageSelect, scaleSelect)) {
            selector.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (event.getTarget() == selector) {
                        updateControls();
                    }
                }
            });
        }
        resetButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (AUDIO_TAB.equals(activeTab)) {
                    audioPage.setValue(audio.defaults);
                    updateControls();
                } else if (GRAPHICS_TAB.equals(activeTab)) {
                    graphicsPage.setValue(graphics.defaultsForCurrentMonitor());
                    updateControls();
                } else if (INTERFACE_TAB.equals(activeTab)) {
                    selectLanguage(localization.defaultLanguage());
                    selectScale(userInterface.defaultScalePercent);
                    updateControls();
                } else if (GENERAL_TAB.equals(activeTab)) {
                    developerMode.setChecked(general.defaultDeveloperMode);
                }
            }
        });
        applyButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (AUDIO_TAB.equals(activeTab)) {
                    audio.apply(audioPage.value());
                    updateControls();
                } else if (GRAPHICS_TAB.equals(activeTab)) {
                    applyGraphics();
                } else if (INTERFACE_TAB.equals(activeTab)) {
                    localization.selectLanguage(selectedLanguage());
                    userInterface.setScalePercent(selectedScale());
                    updateControls();
                } else if (GENERAL_TAB.equals(activeTab)) {
                    general.setDeveloperMode(developerMode.isChecked());
                    updateControls();
                }
            }
        });

        for (String key : new String[]{GENERAL_TAB, INTERFACE_TAB, GRAPHICS_TAB,
            AUDIO_TAB, "settings.controls"}) {
            var tab = new UiButton("", font, palette, drawables);
            tab.pad(0f, 10f, 0f, 10f);
            tab.getLabel().setAlignment(Align.center);
            tab.getLabel().setEllipsis(true);
            styleSelection(tab);

            var page = switch (key) {
                case GRAPHICS_TAB -> graphicsPage;
                case AUDIO_TAB -> audioPage;
                default -> new Table();
            };
            page.top().left();
            if (GENERAL_TAB.equals(key)) {
                page.add(developerModeLabel).expandX().left().padRight(12f);
                page.add(developerMode).minWidth(110f).height(36f);
            } else if (INTERFACE_TAB.equals(key)) {
                page.defaults().spaceBottom(6f);
                page.add(languageLabel).expandX().left().padRight(12f);
                page.add(languageSelect).fillX().height(34f).row();
                page.add(scaleLabel).expandX().left().padRight(12f);
                page.add(scaleSelect).fillX().height(34f);
            }
            tab.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (tab.isChecked()) {
                        pageCell.setActor(page);
                        activeTab = key;
                        updateControls();
                    }
                }
            });
            selection.add(tab);
            tabs.put(key, tab);
            tabBar.add(tab);
        }
        refreshLanguage();
    }

    @Override
    public void open(Stage stage) {
        if (getStage() != stage) {
            developerMode.setChecked(general.developerMode());
            graphicsPage.setValue(graphics.current());
            selectLanguage(Localization.getInstance().language());
            selectScale(userInterface.scalePercent());
            audioPage.setValue(audio.current());
            updateControls();
        }
        super.open(stage);
    }

    @Override
    protected void requestClose() {
        if (GRAPHICS_TAB.equals(activeTab) && graphicsPage.closeOpenSelector()) {
            return;
        }
        if (INTERFACE_TAB.equals(activeTab)) {
            for (var selector : List.of(languageSelect, scaleSelect)) {
                if (selector.getList().isTouchable()) {
                    selector.hideScrollPane();
                    return;
                }
            }
        }
        if (!hasUnappliedChanges()) {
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
        developerModeLabel.setText(localization.get("settings.developerMode"));
        languageLabel.setText(localization.get("ui.language"));
        scaleLabel.setText(localization.get("settings.interfaceScale"));
        if (getStage() == null || appliedLanguage.equals(selectedLanguage())) {
            selectLanguage(localization.language());
        }
        appliedLanguage = localization.language();
        graphicsPage.updateLanguage();
        audioPage.updateLanguage();
        updateControls();
    }

    private void updateControls() {
        boolean enabled = developerMode.isChecked();
        developerMode.setText(Localization.getInstance().get(enabled ? "ui.on" : "ui.off"));
        if (AUDIO_TAB.equals(activeTab)) {
            var draft = audioPage.value();
            resetButton.setDisabled(draft.equals(audio.defaults));
            applyButton.setDisabled(draft.equals(audio.current()));
        } else if (GRAPHICS_TAB.equals(activeTab)) {
            var draft = graphicsPage.value();
            resetButton.setDisabled(draft.equals(graphics.defaultsForCurrentMonitor()));
            applyButton.setDisabled(draft.equals(graphics.current()));
        } else if (INTERFACE_TAB.equals(activeTab)) {
            var localization = Localization.getInstance();
            resetButton.setDisabled(selectedLanguage().equals(localization.defaultLanguage())
                && selectedScale() == userInterface.defaultScalePercent);
            applyButton.setDisabled(!hasInterfaceChanges());
        } else {
            boolean inGeneral = GENERAL_TAB.equals(activeTab);
            resetButton.setDisabled(!inGeneral || enabled == general.defaultDeveloperMode);
            applyButton.setDisabled(!inGeneral || enabled == general.developerMode());
        }
    }

    private boolean hasUnappliedChanges() {
        return developerMode.isChecked() != general.developerMode() || !graphicsPage.value().equals(graphics.current())
            || hasInterfaceChanges() || !audioPage.value().equals(audio.current());
    }

    private boolean hasInterfaceChanges() {
        return !selectedLanguage().equals(Localization.getInstance().language()) || selectedScale() != userInterface.scalePercent();
    }

    private int selectedScale() {
        return userInterface.scaleOptions.get(scaleSelect.getSelectedIndex());
    }

    private void selectScale(int percent) {
        scaleSelect.setSelectedIndex(userInterface.scaleOptions.indexOf(percent));
    }

    private String selectedLanguage() {
        return languageCodes.get(languageSelect.getSelectedIndex());
    }

    private void selectLanguage(String code) {
        languageSelect.setSelectedIndex(languageCodes.indexOf(code));
    }

    private void applyGraphics() {
        var draft = graphicsPage.value();
        var rollback = currentDisplay(graphics.current());
        boolean changeDisplay = draft.changesDisplayFrom(graphics.current()) || draft.fullscreen() != rollback.fullscreen();
        if (!graphics.apply(draft, changeDisplay)) {
            restoreGraphics(rollback);
            showGraphicsError("graphics.applyFailed");
            return;
        }
        if (!changeDisplay) {
            confirmGraphics(draft);
            return;
        }

        var localization = Localization.getInstance();
        long openedAt = TimeUtils.millis();
        var confirmation = new ConfirmationWindow(localization.get("graphics.keepTitle"),
            localization.get("graphics.keepPrompt"), localization.get("graphics.keep"),
            () -> {
                if (TimeUtils.timeSinceMillis(openedAt) < DISPLAY_PREVIEW_MILLIS) {
                    confirmGraphics(draft);
                } else {
                    restoreGraphics(rollback);
                }
            }, () -> restoreGraphics(rollback)) {
            @Override
            public void act(float delta) {
                super.act(delta);
                if (TimeUtils.timeSinceMillis(openedAt) >= DISPLAY_PREVIEW_MILLIS) {
                    requestClose();
                }
            }
        };
        confirmation.open(getStage());
    }

    private void confirmGraphics(Options draft) {
        graphics.confirm(draft);
        updateControls();
    }

    private void restoreGraphics(Options rollback) {
        if (!graphics.apply(rollback, true)) {
            Gdx.app.error("GraphicsSettings", "Could not restore the previous display mode");
            var size = graphics.defaults.resolution();
            var windowed = new Options(false, size, rollback.vsync(), rollback.fpsLimit());
            if (graphics.apply(windowed, true)) {
                graphics.confirm(windowed);
            }
        }
        graphicsPage.setValue(graphics.current());
        updateControls();
    }

    private static Options currentDisplay(Options applied) {
        var display = Gdx.graphics;
        var size = new Resolution(display.getWidth(), display.getHeight());
        if (display.isFullscreen()) {
            var mode = display.getDisplayMode(display.getMonitor());
            size = new Resolution(mode.width, mode.height);
        }
        return new Options(display.isFullscreen(), size, applied.vsync(), applied.fpsLimit());
    }

    private void showGraphicsError(String key) {
        var localization = Localization.getInstance();
        var window = new GraphicsErrorWindow(localization.get("settings.graphics"), localization.get(key));
        window.open(getStage());
    }

    private static final class GraphicsErrorWindow extends FloatingWindow {
        GraphicsErrorWindow(String title, String message) {
            super(title);
            setModal(true);
            var palette = SettingsLoader.getInstance().palette;
            getContentTable().add(new UiLabel(message, UiFonts.getInstance().primary(), palette.text));
        }
    }

    private static void styleSelection(UiButton button) {
        var style = button.getStyle();
        style.checked = style.down;
        style.checkedOver = style.checked;
        style.checkedFontColor = style.downFontColor;
        style.checkedOverFontColor = style.checkedFontColor;
    }
}
