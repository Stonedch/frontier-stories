package frontierstories.client.ui.components;

import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import frontierstories.client.input.SquadInput;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.window.InventoryWindow;
import frontierstories.client.ui.window.PrioritiesWindow;
import frontierstories.client.ui.window.SquadsWindow;
import frontierstories.common.simulation.InventorySystem;

import java.util.function.Consumer;

import static frontierstories.client.localization.Localization.text;

public final class GameBar extends Table {
    private final Table panels = new Table();

    private final ArchitectPanel architect;

    private final UiButton architectButton;

    private final SquadInput input;

    private final UnitInfoPanel info;

    private final UiButton infoButton;

    private final StatsPanel stats;

    private final UiButton statsButton;

    private final SquadsWindow squads;

    private final PrioritiesWindow priorities;

    private final UiButton prioritiesButton;

    private final Cell<UiButton> developerCell;

    private final InventoryWindow inventory;

    private final UiButton inventoryButton;

    public GameBar(UiStage stage, SquadSelection selection, InventorySystem items,
                   SquadInput input, Consumer<SquadInput.AreaOrder> selectOrder, Runnable openDeveloper, Runnable openMenu) {
        var theme = stage.theme();
        this.input = input;
        info = new UnitInfoPanel(stage, selection);
        infoButton = new UiButton(text("unit.info"), theme.accent, () -> togglePanel(info));
        infoButton.setProgrammaticChangeEvents(false);
        infoButton.setDisabled(!info.available());
        pad(0, 12, 12, 12);
        defaults().size(100, 34).space(6);
        architect = new ArchitectPanel(theme, input, selectOrder);
        architectButton = new UiButton(text("architect.title"), theme.accent, this::toggleArchitect);
        architectButton.setProgrammaticChangeEvents(false);
        add(architectButton).width(124);
        add(infoButton);
        stats = new StatsPanel(theme, selection);
        statsButton = new UiButton(text("stats.title"), theme.accent, this::toggleStats);
        statsButton.setProgrammaticChangeEvents(false);
        statsButton.setDisabled(!stats.available());
        add(statsButton);
        inventory = new InventoryWindow(stage, selection, items);
        inventoryButton = new UiButton(text("inventory.title"), theme.primary, inventory::open);
        inventoryButton.setDisabled(!inventory.available());
        add(inventoryButton).width(118);
        squads = new SquadsWindow(stage, selection);
        add(new UiButton(text("squads.title"), theme.primary, squads::open));
        priorities = new PrioritiesWindow(stage, selection);
        prioritiesButton = new UiButton(text("priorities.title"), theme.primary, priorities::open);
        prioritiesButton.setDisabled(!priorities.available());
        add(prioritiesButton).width(124);
        developerCell = add((UiButton) null);
        setDeveloper(stage, openDeveloper);
        add().expandX().width(0);
        add(new UiButton(text("menu.title"), theme.primary, openMenu));
    }

    public Table panels() {
        return panels;
    }

    public void toggleArchitect() {
        togglePanel(architect);
    }

    public void toggleStats() {
        if (stats.available()) togglePanel(stats);
    }

    private void togglePanel(Table panel) {
        boolean opening = panel.getParent() == null;
        if (stats.getParent() != null) stats.select(null);
        if (architect.getParent() != null && input.areaOrder() != null) input.cancel();
        panels.clearChildren();
        if (opening) panels.add(panel).padTop(6);
        architectButton.setChecked(architect.getParent() != null);
        infoButton.setChecked(info.getParent() != null);
        statsButton.setChecked(stats.getParent() != null);
        panels.invalidateHierarchy();
    }

    public void setDeveloper(UiStage stage, Runnable open) {
        developerCell.setActor(open == null ? null : new UiButton(text("developer.title"), stage.theme().primary, () -> {
            input.cancel();
            open.run();
        }));
        developerCell.width(open == null ? 0 : 120);
        invalidateHierarchy();
    }

    public void restoreWindows(UiStage stage) {
        if (stage.wasOpen(InventoryWindow.class)) inventory.open();
        if (stage.wasOpen(SquadsWindow.class)) squads.open();
        if (stage.wasOpen(PrioritiesWindow.class)) priorities.open();
    }

    @Override
    public void act(float delta) {
        prioritiesButton.setDisabled(!priorities.available());
        infoButton.setDisabled(!info.available());
        if (infoButton.isDisabled() && info.getParent() != null) togglePanel(info);
        statsButton.setDisabled(!stats.available());
        if (statsButton.isDisabled() && stats.getParent() != null) togglePanel(stats);
        inventoryButton.setDisabled(!inventory.available());
        super.act(delta);
    }
}
