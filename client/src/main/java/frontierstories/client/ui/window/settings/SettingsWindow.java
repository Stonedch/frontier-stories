package frontierstories.client.ui.window.settings;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.config.AudioSettings;
import frontierstories.client.config.ControlSettings;
import frontierstories.client.config.DeveloperSettings;
import frontierstories.client.config.GeneralSettings;
import frontierstories.client.config.GraphicsSettings;
import frontierstories.client.config.GraphicsSettings.DisplayMode;
import frontierstories.client.config.InterfaceSettings;
import frontierstories.client.input.InputAction;
import frontierstories.client.input.InputActions;
import frontierstories.client.input.InputBinding;
import frontierstories.client.localization.Localization;
import frontierstories.client.ui.kit.UiSelector;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.UiStepper;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.panel.Divider;
import frontierstories.client.ui.kit.panel.TabPanel;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.common.config.GameClockSettings;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

import static frontierstories.client.localization.Localization.text;

public final class SettingsWindow extends ModalWindow {
    private static final int DEVELOPER_TAB = 5;

    private static final float FIELD_GAP = 6;

    private static final float FIELD_HEIGHT = 32;

    private static final float ROW_INSET = 8;

    private static final float GROUP_GAP = 14;

    private static final class Section {
        private final Map<String, Supplier<String>> fields = new LinkedHashMap<>();

        void add(String key, Supplier<String> read) {
            fields.put(key, read);
        }

        Map<String, String> values() {
            var result = new LinkedHashMap<String, String>();
            fields.forEach((key, read) -> result.put(key, read.get()));
            return result;
        }
    }

    private record Resolution(int width, int height) {
        @Override public String toString() { return width + " x " + height; }
    }

    private final Section general = new Section();

    private final Section ui = new Section();

    private final Section graphics = new Section();

    private final Section audio = new Section();

    private final UiLabel status;

    private final UiButton revert;

    private TabPanel tabs;

    private ControlSettings keys;

    private final List<TextField> speedFields = new ArrayList<>();

    private TextField minZoom;

    private TextField maxZoom;

    public SettingsWindow(UiStage stage) {
        super(stage, 560, text("menu.settings"));
        status = new UiLabel("", stage.theme().title, Align.left);
        status.setEllipsis(true);
        var theme = stage.theme();
        revert = new UiButton(text("settings.revert"), theme.primary, this::revertTab);
        var actions = new Table();
        actions.add(status).minWidth(0).growX().padRight(FIELD_GAP);
        actions.add(revert).size(88, FIELD_HEIGHT).padRight(FIELD_GAP);
        actions.add(new UiButton(text("settings.apply"), theme.accent, this::applyChanges)).size(88, FIELD_HEIGHT);
        row();
        add(new Divider(theme)).growX().height(1).pad(0, 20, 0, 20).row();
        add(actions).growX().pad(10, 20, 12, 20);
        build(0);
    }

    // Keep the settings editor reachable even when the chosen window limit is tiny.
    @Override
    public float getMaxWidth() {
        return Math.min(stage.getWidth(), Math.max(280, super.getMaxWidth()));
    }

    @Override
    public float getMaxHeight() {
        return Math.min(stage.getHeight(), Math.max(180, super.getMaxHeight()));
    }

    private void build(int index) {
        content.clearChildren();
        var theme = stage.theme();
        tabs = new TabPanel(theme);
        tabs.addTab(text("settings.general"), general(stage.session().general()));
        tabs.addTab(text("settings.interface"), interfacePage(stage.settings()));
        tabs.addTab(text("settings.graphics"), graphics(stage.session().graphics()));
        tabs.addTab(text("settings.audio"), audio(stage.session().audio()));
        keys = new ControlSettings(stage.session().controls());
        tabs.addTab(text("settings.controls"), controls(new GameClockSettings()));
        if (stage.session().general().developerMode()) {
            tabs.addTab(text("developer.title"), developer(stage.session().developer()));
        } else if (index == DEVELOPER_TAB) {
            index = 0;
        }
        tabs.onSelect(() -> status.setText(""));
        tabs.select(index);
        content.add(tabs).grow().minHeight(400);
        body.setScrollX(0);
        body.setScrollY(0);
        body.updateVisualScroll();
        invalidateHierarchy();
    }

    public void openDeveloper() {
        if (!stage.session().general().developerMode()) return;
        tabs.select(DEVELOPER_TAB);
        body.setScrollY(0);
        body.updateVisualScroll();
        open();
    }

    private void revertTab() {
        var defaults = switch (tabs.selectedIndex()) {
            case 0 -> general(new GeneralSettings());
            case 1 -> interfacePage(new InterfaceSettings());
            case 2 -> graphics(new GraphicsSettings());
            case 3 -> audio(new AudioSettings());
            case 4 -> {
                keys = new ControlSettings();
                yield controls(new GameClockSettings());
            }
            case DEVELOPER_TAB -> developer(DeveloperSettings.defaults());
            default -> null;
        };
        if (defaults == null) return;
        tabs.replaceSelected(defaults);
        status.setText("");
        body.setScrollY(0);
        body.updateVisualScroll();
    }

    @Override
    public void requestClose() {
        stage.bindingCapture().cancel();
        super.requestClose();
        build(tabs.selectedIndex());
    }

    private void applyChanges() {
        Gdx.app.postRunnable(() -> {
            if (getStage() == stage) applyDraft();
        });
    }

    private void applyDraft() {
        var session = stage.session();
        var previousUi = session.ui();
        boolean developerMode = session.general().developerMode();
        int index = tabs.selectedIndex();
        String message = "settings.applied";
        try {
            var nextGeneral = new GeneralSettings(general.values());
            var nextUi = new InterfaceSettings(ui.values());
            var nextGraphics = new GraphicsSettings(graphics.values());
            var nextAudio = new AudioSettings(audio.values());
            var nextDeveloper = developerMode && nextGeneral.developerMode() ? developerDraft() : null;
            var settings = session.apply(nextGeneral, nextUi, nextGraphics, nextAudio, keys);
            if (nextDeveloper != null) session.setDeveloper(nextDeveloper);
            settings.save();
        } catch (IOException error) {
            Gdx.app.error("SettingsWindow", "Cannot save settings", error);
            message = "settings.saveFailed";
        } catch (IllegalArgumentException ex) {
            status.setText("settings.displayError".equals(ex.getMessage()) ? text("settings.displayError") : ex.getMessage());
            return;
        }
        boolean modeChanged = developerMode != session.general().developerMode();
        if (modeChanged && index == DEVELOPER_TAB) index = 0;
        if (!previousUi.sameTheme(session.ui())) {
            stage.rebuild();
            if (stage.getKeyboardFocus() instanceof SettingsWindow window) {
                window.tabs.select(index);
                window.status.setText(text(message));
            }
        } else {
            if (modeChanged) build(index);
            stage.refreshSettings();
            status.setText(text(message));
        }
    }

    private Table general(GeneralSettings settings) {
        var page = new Table().top();
        group(page, "settings.group.developer");
        toggle(page, general, "developerMode", "settings.developerMode", settings.developerMode());
        return page;
    }

    private Table developer(DeveloperSettings settings) {
        var page = new Table().top();
        var theme = stage.theme();
        page.add(new UiLabel(text("developer.sessionOnly"), theme.label, Align.left)).growX().padLeft(ROW_INSET).row();
        group(page, "developer.speeds");
        speedFields.clear();
        for (float speed : settings.speeds()) {
            if (speed > 0) speedFields.add(decimal(speed));
        }
        var rows = new Table();
        page.add(rows).growX().row();
        speedRows(rows);
        page.add(new UiButton(text("developer.addSpeed"), theme.primary, () -> {
            var field = new TextField("", theme.textField);
            speedFields.add(field);
            speedRows(rows);
            stage.setKeyboardFocus(field);
        })).height(FIELD_HEIGHT).growX().pad(FIELD_GAP, ROW_INSET, 0, ROW_INSET).row();
        group(page, "developer.zoom");
        minZoom = decimal(settings.minZoom());
        maxZoom = decimal(settings.maxZoom());
        control(page, "developer.minZoom", minZoom);
        control(page, "developer.maxZoom", maxZoom);
        return page;
    }

    private TextField decimal(float value) {
        return new TextField(Float.toString(value).replaceFirst("\\.0$", ""), stage.theme().textField);
    }

    private void speedRows(Table rows) {
        rows.clearChildren();
        for (var field : speedFields) {
            var row = settingsRow(rows, text("developer.multiplier"));
            row.add(field).width(122).height(FIELD_HEIGHT).padRight(FIELD_GAP);
            var remove = new UiButton(text("editor.remove"), stage.theme().danger, () -> {
                speedFields.remove(field);
                speedRows(rows);
            });
            remove.setDisabled(speedFields.size() == 1);
            row.add(remove).width(92).height(FIELD_HEIGHT);
        }
    }

    private DeveloperSettings developerDraft() {
        try {
            var speeds = new ArrayList<Float>();
            speeds.add(0f);
            for (var field : speedFields) speeds.add(decimalValue(field));
            return new DeveloperSettings(speeds, decimalValue(minZoom), decimalValue(maxZoom));
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException(text("developer.invalidNumber"));
        }
    }

    private float decimalValue(TextField field) {
        return Float.parseFloat(field.getText().strip().replace(',', '.'));
    }

    private Table interfacePage(InterfaceSettings settings) {
        var page = new Table().top();
        group(page, "settings.group.preferences");
        var language = new UiSelector<>(stage.theme(), InterfaceSettings.LANGUAGES, settings.language(), Localization::languageName);
        control(page, "settings.language", language);
        ui.add("language", language::value);
        percent(page, ui, "scale.default", "settings.interfaceScale", settings.scalePercent(), 50, 150);
        percent(page, ui, "interfaceOpacityPercent", "settings.interfaceOpacity", settings.interfaceOpacityPercent(), 1, 100);
        percent(page, ui, "textOpacityPercent", "settings.textOpacity", settings.textOpacityPercent(), 1, 100);
        toggle(page, ui, "showFps", "settings.showFps", settings.showFps());
        group(page, "settings.group.windows");
        percent(page, ui, "maxWindowSizePercent", "settings.maxWindowSize", settings.maxWindowSizePercent(), 1, 100);
        percent(page, ui, "windowOpacityPercent", "settings.windowOpacity", settings.windowOpacityPercent(), 1, 100);
        toggle(page, ui, "rememberWindowPositions", "settings.rememberWindowPositions", settings.rememberWindowPositions());
        toggle(page, ui, "rememberWindowSizes", "settings.rememberWindowSizes", settings.rememberWindowSizes());
        group(page, "settings.palette");
        page.add(palette(settings)).growX().pad(FIELD_GAP, ROW_INSET, 0, ROW_INSET).row();
        return page;
    }

    private Table palette(InterfaceSettings settings) {
        var grid = new Table();
        var theme = stage.theme();
        int column = 0;
        for (String name : InterfaceSettings.PALETTE) {
            String hex = settings.color(name);
            var entry = new Table();
            var value = new TextField(hex, theme.textField);
            value.setMaxLength(7);
            var swatch = new Image(theme.swatch(hex));
            value.setTextFieldListener((field, key) -> {
                if (field.getText().matches("#[0-9a-fA-F]{6}")) swatch.setDrawable(theme.swatch(field.getText()));
            });
            ui.add("palette." + name, () -> {
                String color = value.getText().strip().toUpperCase(Locale.ROOT);
                if (!color.matches("#[0-9A-F]{6}")) {
                    throw new IllegalArgumentException(text("palette." + name) + "  #RRGGBB");
                }
                return color;
            });
            entry.add(swatch).size(16).padRight(8);
            entry.add(new UiLabel(text("palette." + name), theme.label, Align.left)).expandX().left();
            entry.add(value).width(106).height(FIELD_HEIGHT).padLeft(8);
            grid.add(entry).uniformX().growX().height(FIELD_HEIGHT)
                .padTop(column < 2 ? 0 : FIELD_GAP).padRight(column % 2 == 0 ? 9 : 0)
                .padLeft(column % 2 == 0 ? 0 : 9);
            if (++column % 2 == 0) grid.row();
        }
        return grid;
    }

    private Table graphics(GraphicsSettings config) {
        var page = new Table().top();
        group(page, "settings.group.display");
        var mode = new UiSelector<>(stage.theme(), List.of(DisplayMode.values()), config.displayMode,
            value -> text("graphics." + value.name().toLowerCase(Locale.ROOT)));
        control(page, "graphics.displayMode", mode);
        graphics.add("displayMode", () -> mode.value().name().toLowerCase(Locale.ROOT));
        var configured = new Resolution(config.width, config.height);
        var modes = new ArrayList<Resolution>();
        for (var display : Gdx.graphics.getDisplayModes()) {
            var resolution = new Resolution(display.width, display.height);
            if (!modes.contains(resolution)) modes.add(resolution);
        }
        modes.sort(Comparator.comparingInt(Resolution::width).thenComparingInt(Resolution::height));
        var desktop = Gdx.graphics.getDisplayMode();
        var nativeSize = new Resolution(desktop.width, desktop.height);
        if (!modes.contains(nativeSize)) modes.add(nativeSize);
        var resolution = new UiSelector<>(stage.theme(), modes, modes.contains(configured) ? configured : nativeSize,
            Resolution::toString);
        var row = new Table();
        page.add(row).growX().row();
        Runnable syncMode = () -> {
            row.clearChildren();
            if (mode.value() != DisplayMode.WINDOWED) control(row, "graphics.resolution", resolution);
        };
        syncMode.run();
        mode.onChange(syncMode);
        graphics.add("width", () -> Integer.toString(mode.value() == DisplayMode.WINDOWED
            ? config.width : resolution.value().width()));
        graphics.add("height", () -> Integer.toString(mode.value() == DisplayMode.WINDOWED
            ? config.height : resolution.value().height()));
        group(page, "settings.group.framerate");
        toggle(page, graphics, "vsync", "graphics.vsync", config.vsync);
        fps(page, "fpsLimit", config.fpsLimit);
        fps(page, "backgroundFpsLimit", config.backgroundFpsLimit);
        group(page, "settings.group.rendering");
        var samples = List.of(0, 2, 4, 8).stream().filter(n -> n <= stage.session().maxSamples()).toList();
        var msaa = new UiSelector<>(stage.theme(), samples, samples.contains(config.msaa) ? config.msaa : 0,
            value -> value == 0 ? text("ui.off") : value + "x");
        control(page, "graphics.msaa", msaa);
        graphics.add("msaa", () -> msaa.value().toString());
        toggle(page, graphics, "backgroundAnimation", "graphics.backgroundAnimation", config.backgroundAnimation);
        return page;
    }

    private Table audio(AudioSettings config) {
        var page = new Table().top();
        group(page, "settings.group.playback");
        toggle(page, audio, "enabled", "settings.sound", config.enabled());
        group(page, "settings.group.volume");
        percent(page, audio, "volume.master.default", "settings.masterVolume", config.masterVolume(), 0, 100);
        percent(page, audio, "volume.music.default", "settings.musicVolume", config.musicVolume(), 0, 100);
        return page;
    }

    private void toggle(Table page, Section section, String key, String label, boolean value) {
        var choice = new UiSelector<>(stage.theme(), List.of(true, false), value,
            selected -> text(selected ? "ui.enabled" : "ui.disabled"));
        control(page, label, choice);
        section.add(key, () -> choice.value().toString());
    }

    private TextField numeric(int value) {
        var field = new TextField(Integer.toString(value), stage.theme().textField);
        field.setTextFieldFilter(new TextField.TextFieldFilter.DigitsOnlyFilter());
        field.setMaxLength(10);
        return field;
    }

    private void percent(Table page, Section section, String key, String label, int value, int min, int max) {
        var field = numeric(value);
        var widget = new UiStepper(stage.theme(), field, min, max);
        controlWithHint(page, label, widget, "%");
        section.add(key, () -> integer(field, label, min, max));
    }

    private void fps(Table page, String key, int value) {
        var field = numeric(value);
        var widget = new UiStepper(stage.theme(), field, 0, Integer.MAX_VALUE);
        controlWithHint(page, "graphics." + key, widget, "0 = " + text("graphics.unlimited"));
        graphics.add(key, () -> integer(field, "graphics." + key, 0, Integer.MAX_VALUE));
    }

    private void controlWithHint(Table page, String label, UiStepper widget, String hint) {
        var line = settingsRow(page, text(label));
        line.add(new UiLabel(hint, stage.theme().smallLabel, Align.right)).padRight(FIELD_GAP);
        line.add(widget).width(220).height(FIELD_HEIGHT);
    }

    private String integer(TextField field, String label, int min, int max) {
        try {
            int value = Integer.parseInt(field.getText());
            if (value >= min && value <= max) return Integer.toString(value);
        } catch (NumberFormatException ignored) {
            // Empty and overflowing values share the range message.
        }
        throw new IllegalArgumentException(text(label) + "  (" + min + " - " + max + ")");
    }

    private void control(Table page, String label, Actor widget) {
        var line = settingsRow(page, text(label));
        line.add(widget).width(220).height(FIELD_HEIGHT);
    }

    private Table settingsRow(Table page, String label) {
        var line = new Table();
        line.add(new UiLabel(label, stage.theme().label, Align.left)).expandX().left().padRight(8);
        page.add(line).growX().height(FIELD_HEIGHT).pad(FIELD_GAP, ROW_INSET, 0, ROW_INSET).row();
        return line;
    }

    private Table controls(GameClockSettings clock) {
        var page = new Table().top();
        group(page, "settings.group.camera");
        binding(page, text("controls.up"), InputActions.CAMERA_UP);
        binding(page, text("controls.down"), InputActions.CAMERA_DOWN);
        binding(page, text("controls.left"), InputActions.CAMERA_LEFT);
        binding(page, text("controls.right"), InputActions.CAMERA_RIGHT);
        binding(page, text("controls.boost"), InputActions.CAMERA_BOOST);
        binding(page, text("controls.drag"), InputActions.CAMERA_DRAG);
        binding(page, text("controls.zoomIn"), InputActions.CAMERA_ZOOM_IN);
        binding(page, text("controls.zoomOut"), InputActions.CAMERA_ZOOM_OUT);
        group(page, "settings.group.squad");
        binding(page, text("controls.squadSelect"), InputActions.SQUAD_SELECT);
        binding(page, text("controls.squadMove"), InputActions.SQUAD_MOVE);
        binding(page, text("controls.squadPrevious"), InputActions.SQUAD_PREVIOUS);
        binding(page, text("controls.squadNext"), InputActions.SQUAD_NEXT);
        binding(page, text("controls.switchModifier"), InputActions.SQUAD_SWITCH);
        binding(page, text("controls.squadAll"), InputActions.SQUAD_ALL);
        binding(page, text("controls.squadMulti"), InputActions.SQUAD_MULTI);
        for (int i = 0; i < InputActions.SQUAD_MEMBERS.size(); i++) {
            binding(page, Localization.format("controls.squadMember", Integer.toString(i + 1)),
                InputActions.SQUAD_MEMBERS.get(i));
        }
        group(page, "settings.group.time");
        binding(page, text("controls.pause"), InputActions.TIME_PAUSE);
        for (float speed : clock.speeds) {
            binding(page, Localization.format("controls.speed", Localization.speedLabel(speed)), InputActions.timeSpeed(speed));
        }
        group(page, "settings.group.game");
        binding(page, text("menu.quickSave"), InputActions.QUICK_SAVE);
        binding(page, text("menu.quickLoad"), InputActions.QUICK_LOAD);
        binding(page, text("controls.rotateEntity"), InputActions.ROTATE_ENTITY);
        group(page, "settings.group.interface");
        binding(page, text("controls.menu"), InputActions.MENU);
        binding(page, text("architect.title"), InputActions.ARCHITECT);
        binding(page, text("stats.title"), InputActions.STATS);
        binding(page, text("inventory.title"), InputActions.INVENTORY);
        return page;
    }

    private void binding(Table page, String name, InputAction action) {
        var line = new Table().top();
        line.add(new UiLabel(name, stage.theme().label, Align.left)).expandX().left().top().height(FIELD_HEIGHT);
        var buttons = new Table();
        line.add(buttons).right().top();
        line.add(new UiButton("+", stage.theme().accent, () -> capture(buttons, action, -1)))
            .size(FIELD_HEIGHT).top().padLeft(FIELD_GAP);
        page.add(line).growX().pad(FIELD_GAP, ROW_INSET, 0, ROW_INSET).row();
        refreshBindings(buttons, action);
    }

    private void refreshBindings(Table buttons, InputAction action) {
        buttons.clearChildren();
        var values = keys.bindings(action);
        var theme = stage.theme();
        if (values.isEmpty()) {
            buttons.add(new UiLabel(text("controls.unbound"), theme.title, Align.right)).height(FIELD_HEIGHT);
        }
        for (int i = 0; i < values.size(); i++) {
            int index = i;
            if (i > 0 && i % 2 == 0) buttons.row();
            var edit = new UiButton(values.get(i).label(), theme.primary, () -> capture(buttons, action, index));
            buttons.add(edit).size(118, FIELD_HEIGHT).space(FIELD_GAP);
            buttons.add(new UiButton("-", theme.danger, () -> {
                var next = new ArrayList<>(keys.bindings(action));
                next.remove(index);
                keys.setBindings(action, next);
                status.setText("");
                refreshBindings(buttons, action);
            })).size(FIELD_HEIGHT).space(FIELD_GAP);
        }
        buttons.invalidateHierarchy();
    }

    private void capture(Table buttons, InputAction action, int index) {
        boolean mouseOnly = action.equals(InputActions.CAMERA_DRAG) || action.equals(InputActions.SQUAD_SELECT)
            || action.equals(InputActions.SQUAD_MOVE);
        boolean menu = action.equals(InputActions.MENU);
        status.setText(text(mouseOnly ? "controls.pressMouse" : menu ? "controls.pressKey" : "controls.press"));
        stage.bindingCapture().begin(binding -> {
            status.setText("");
            if (binding == null) return;
            if ((mouseOnly && binding.type() != InputBinding.Type.BUTTON)
                || (action.equals(InputActions.ROTATE_ENTITY) && binding.type() == InputBinding.Type.BUTTON
                    && (binding.code() == Input.Buttons.LEFT || binding.code() == Input.Buttons.RIGHT))
                || (menu && binding.type() != InputBinding.Type.KEY)
                || (binding.type() == InputBinding.Type.SCROLL && !allowsScroll(action))) {
                status.setText(text("controls.unsupported"));
                return;
            }
            var next = new ArrayList<>(keys.bindings(action));
            if (next.contains(binding)) {
                if (next.indexOf(binding) != index) status.setText(text("controls.duplicate"));
                return;
            }
            if (index < 0) next.add(binding);
            else next.set(index, binding);
            keys.setBindings(action, next);
            refreshBindings(buttons, action);
        });
    }

    private boolean allowsScroll(InputAction action) {
        return !List.of(InputActions.CAMERA_UP, InputActions.CAMERA_DOWN, InputActions.CAMERA_LEFT,
            InputActions.CAMERA_RIGHT, InputActions.CAMERA_BOOST, InputActions.SQUAD_SWITCH,
            InputActions.SQUAD_MULTI, InputActions.ROTATE_ENTITY).contains(action);
    }

    private void group(Table page, String titleKey) {
        var theme = stage.theme();
        var heading = new Table();
        heading.add(new UiLabel(text(titleKey), theme.title, Align.left)).padRight(10);
        heading.add(new Divider(theme)).growX().height(1);
        float gap = page.getChildren().size == 0 ? 0 : GROUP_GAP;
        page.add(heading).growX().height(24).pad(gap, ROW_INSET, 0, ROW_INSET).row();
    }
}
