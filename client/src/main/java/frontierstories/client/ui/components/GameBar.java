package frontierstories.client.ui.components;

import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import frontierstories.client.input.SquadInput;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.window.ArchitectWindow;
import frontierstories.client.ui.window.InventoryWindow;
import frontierstories.client.ui.window.PrioritiesWindow;
import frontierstories.client.ui.window.SquadsWindow;
import frontierstories.client.ui.window.StatsWindow;
import frontierstories.client.ui.window.UnitInfoWindow;
import frontierstories.common.simulation.InventorySystem;

import java.util.function.Consumer;

import static frontierstories.client.localization.Localization.text;

public final class GameBar extends Table {
    private final ArchitectWindow architect;

    private final UiButton architectButton;

    private final SquadInput input;

    private final UnitInfoWindow info;

    private final UiButton infoButton;

    private final StatsWindow stats;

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
        info = new UnitInfoWindow(stage, selection);
        infoButton = new UiButton(text("unit.info"), theme.primary, info::open);
        infoButton.setDisabled(!info.available());
        pad(0, 12, 12, 12);
        defaults().size(100, 34).space(6);
        architect = new ArchitectWindow(stage, selectOrder);
        architectButton = new UiButton(text("architect.title"), theme.primary, () -> {
            if (input.areaOrder() != null) input.cancel();
            else architect.open();
        });
        architectButton.setProgrammaticChangeEvents(false);
        add(architectButton).width(124);
        add(infoButton);
        stats = new StatsWindow(stage, selection);
        statsButton = new UiButton(text("stats.title"), theme.primary, stats::open);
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

    public void setDeveloper(UiStage stage, Runnable open) {
        developerCell.setActor(open == null ? null : new UiButton(text("developer.title"), stage.theme().primary, () -> {
            input.cancel();
            open.run();
        }));
        developerCell.width(open == null ? 0 : 120);
        invalidateHierarchy();
    }

    public void restoreWindows(UiStage stage) {
        if (stage.wasOpen(ArchitectWindow.class)) architect.open();
        if (stage.wasOpen(UnitInfoWindow.class)) info.open();
        if (stage.wasOpen(StatsWindow.class)) stats.open();
        if (stage.wasOpen(InventoryWindow.class)) inventory.open();
        if (stage.wasOpen(SquadsWindow.class)) squads.open();
        if (stage.wasOpen(PrioritiesWindow.class)) priorities.open();
    }

    @Override
    public void act(float delta) {
        architectButton.setChecked(input.areaOrder() != null);
        architectButton.setText(text(switch (input.areaOrder()) {
            case MINE -> "architect.mineOre";
            case CANCEL -> "architect.cancelOrders";
            case null -> "architect.title";
        }));
        prioritiesButton.setDisabled(!priorities.available());
        infoButton.setDisabled(!info.available());
        statsButton.setDisabled(!stats.available());
        inventoryButton.setDisabled(!inventory.available());
        super.act(delta);
    }
}
