package frontierstories.client.ui.components;

import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import frontierstories.client.input.SquadInput;
import frontierstories.client.input.SquadInput.AreaOrder;
import frontierstories.client.ui.kit.UiTheme;
import frontierstories.client.ui.kit.button.UiButton;

import java.util.function.Consumer;

import static frontierstories.client.localization.Localization.text;

public final class ArchitectPanel extends Table {
    private final SquadInput input;

    private final UiButton mine;

    private final UiButton plant;

    private final UiButton harvest;

    private final UiButton cancel;

    public ArchitectPanel(UiTheme theme, SquadInput input, Consumer<AreaOrder> select) {
        this.input = input;
        var tabs = new Table();
        tabs.setTouchable(Touchable.enabled);
        tabs.pad(3);
        mine = new UiButton(text("architect.mineOre"), theme.accent, () -> select.accept(AreaOrder.MINE));
        plant = new UiButton(text("architect.plant"), theme.accent, () -> select.accept(AreaOrder.PLANT));
        plant.setProgrammaticChangeEvents(false);
        harvest = new UiButton(text("architect.harvest"), theme.accent, () -> select.accept(AreaOrder.HARVEST));
        harvest.setProgrammaticChangeEvents(false);
        cancel = new UiButton(text("architect.cancelOrders"), theme.warning, () -> select.accept(AreaOrder.CANCEL));
        mine.setProgrammaticChangeEvents(false);
        cancel.setProgrammaticChangeEvents(false);
        var commands = new Table();
        commands.setTouchable(Touchable.enabled);
        commands.pad(3);
        commands.defaults().size(122, 34).space(4);
        commands.add(mine).row();
        commands.add(plant).row();
        commands.add(harvest).row();
        commands.add(cancel);
        add(tabs).bottom();
        var options = add((Table) null).bottom();
        var orders = new UiButton(text("architect.orders"), theme.accent, () -> {
            if (options.getActor() != null) {
                options.setActor(null);
                if (input.areaOrder() != null) input.cancel();
            } else {
                options.setActor(commands);
            }
            invalidateHierarchy();
        });
        tabs.add(orders).size(80, 34);
    }

    @Override
    public void act(float delta) {
        mine.setChecked(input.areaOrder() == AreaOrder.MINE);
        plant.setChecked(input.areaOrder() == AreaOrder.PLANT);
        harvest.setChecked(input.areaOrder() == AreaOrder.HARVEST);
        cancel.setChecked(input.areaOrder() == AreaOrder.CANCEL);
        super.act(delta);
    }
}
