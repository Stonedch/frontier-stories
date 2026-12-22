package frontierstories.client.ui.components;

import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import frontierstories.client.input.SquadInput;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.presentation.systems.sprites.SpriteRegistry;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.window.FactionsWindow;
import frontierstories.client.ui.window.PrioritiesWindow;
import frontierstories.common.prototypes.PrototypeRegistry;
import frontierstories.common.simulation.GameState;
import frontierstories.common.simulation.InventorySystem;

import java.util.function.Consumer;

import static frontierstories.client.localization.Localization.text;

public final class GameBar extends Table {
    private final Table panels = new Table();

    private final ArchitectPanel architect;

    private final UiButton architectButton;

    private final SquadInput input;

    private final StatsPanel stats;

    private final UiButton statsButton;

    private final SquadsPanel squads;

    private final UiButton squadsButton;

    private final FactionsWindow factions;

    private final PrioritiesWindow priorities;

    private final UiButton prioritiesButton;

    private final Cell<UiButton> developerCell;

    private final InventoryPanel inventory;

    private final UiButton inventoryButton;

    public GameBar(UiStage stage, GameState state, PrototypeRegistry prototypes, SquadSelection selection,
                   InventorySystem items, SpriteRegistry sprites,
                   SquadInput input, Consumer<SquadInput.AreaOrder> selectOrder, Runnable openDeveloper, Runnable openMenu) {
        var theme = stage.theme();
        this.input = input;
        pad(0, 12, 12, 12);
        defaults().size(100, 34).space(6);
        architect = new ArchitectPanel(theme, input, selectOrder);
        architectButton = new UiButton(text("architect.title"), theme.accent, this::toggleArchitect);
        architectButton.setProgrammaticChangeEvents(false);
        add(architectButton).width(124);
        stats = new StatsPanel(stage, selection);
        statsButton = new UiButton(text("stats.title"), theme.accent, this::toggleStats);
        statsButton.setProgrammaticChangeEvents(false);
        statsButton.setDisabled(!stats.available());
        add(statsButton);
        inventory = new InventoryPanel(stage, selection, items, sprites);
        inventoryButton = new UiButton(text("inventory.title"), theme.accent, this::toggleInventory);
        inventoryButton.setProgrammaticChangeEvents(false);
        inventoryButton.setDisabled(!inventory.available());
        add(inventoryButton).width(118);
        squads = new SquadsPanel(stage, selection);
        squadsButton = new UiButton(text("squads.title"), theme.accent, () -> togglePanel(squads));
        squadsButton.setProgrammaticChangeEvents(false);
        add(squadsButton);
        add().expandX().width(0);
        factions = new FactionsWindow(stage, state, prototypes);
        add(new UiButton(text("factions.title"), theme.primary, factions::open));
        priorities = new PrioritiesWindow(stage, selection);
        prioritiesButton = new UiButton(text("priorities.title"), theme.primary, priorities::open);
        prioritiesButton.setDisabled(!priorities.available());
        add(prioritiesButton).width(124);
        developerCell = add((UiButton) null);
        setDeveloper(stage, openDeveloper);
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

    public void toggleInventory() {
        if (!inventory.available()) return;
        if (inventory.getParent() == null) inventory.refresh();
        togglePanel(inventory);
    }

    private void togglePanel(Table panel) {
        boolean opening = panel.getParent() == null;
        if (stats.getParent() != null) stats.select(null);
        if (inventory.getParent() != null) inventory.close();
        if (architect.getParent() != null && input.areaOrder() != null) input.cancel();
        panels.clearChildren();
        if (opening && panel == squads) squads.refresh();
        if (opening) panels.add(panel).padTop(6);
        architectButton.setChecked(architect.getParent() != null);
        statsButton.setChecked(stats.getParent() != null);
        inventoryButton.setChecked(inventory.getParent() != null);
        squadsButton.setChecked(squads.getParent() != null);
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
        if (stage.wasOpen(FactionsWindow.class)) factions.open();
        if (stage.wasOpen(PrioritiesWindow.class)) priorities.open();
    }

    @Override
    public void act(float delta) {
        prioritiesButton.setDisabled(!priorities.available());
        statsButton.setDisabled(!stats.available());
        if (statsButton.isDisabled() && stats.getParent() != null) togglePanel(stats);
        inventoryButton.setDisabled(!inventory.available());
        if (inventoryButton.isDisabled() && inventory.getParent() != null) togglePanel(inventory);
        super.act(delta);
    }
}
