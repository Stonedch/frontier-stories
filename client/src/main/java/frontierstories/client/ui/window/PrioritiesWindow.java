package frontierstories.client.ui.window;

import com.badlogic.gdx.utils.Align;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.localization.Localization;
import frontierstories.client.ui.kit.UiSelector;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.common.components.NameComponent;
import frontierstories.common.components.PrioritiesComponent;
import frontierstories.common.components.PrioritiesComponent.Priority;
import frontierstories.common.ecs.Entity;

import java.util.ArrayList;
import java.util.List;

import static frontierstories.client.localization.Localization.text;

public final class PrioritiesWindow extends ModalWindow {
    private final SquadSelection selection;

    private final List<Entity> units = new ArrayList<>();

    private final List<Entity> displayed = new ArrayList<>();

    public PrioritiesWindow(UiStage stage, SquadSelection selection) {
        super(stage, 760, text("priorities.title"));
        this.selection = selection;
        content.top();
        content.defaults().space(8);
    }

    public boolean available() {
        return selection.roster().size(selection.active()) > 0;
    }

    @Override
    public void open() {
        displayed.clear();
        if (refresh()) super.open();
    }

    @Override
    public void act(float delta) {
        if (!refresh()) {
            requestClose();
            return;
        }
        super.act(delta);
    }

    private boolean refresh() {
        selection.roster().collectMembers(selection.active(), units);
        if (units.isEmpty()) return false;
        if (units.equals(displayed)) return true;
        displayed.clear();
        displayed.addAll(units);
        var theme = stage.theme();
        content.clearChildren();
        content.add(new UiLabel(text("squads.unit"), theme.title, Align.left)).growX();
        content.add(new UiLabel(text("priorities.mineOre"), theme.title, Align.left)).width(132);
        content.add(new UiLabel(text("priorities.planting"), theme.title, Align.left)).width(132);
        content.add(new UiLabel(text("priorities.harvesting"), theme.title, Align.left)).width(132);
        content.add(new UiLabel(text("priorities.rest"), theme.title, Align.left)).width(132).row();
        for (var unit : units) addUnit(unit);
        return true;
    }

    private void addUnit(Entity unit) {
        var name = unit.get(NameComponent.class);
        var label = new UiLabel(name == null ? "-" : Localization.displayName(name.nickname()), stage.theme().label, Align.left);
        label.setEllipsis(true);
        content.add(label).minWidth(0).prefWidth(0).growX();
        var priorities = PrioritiesComponent.of(unit);
        var mining = new UiSelector<>(stage.theme(), List.of(Priority.values()),
            priorities.mineOre(), level -> text("priorities." + level.name()));
        var rest = new UiSelector<>(stage.theme(), List.of(Priority.values()),
            priorities.rest(), level -> text("priorities." + level.name()));
        var planting = new UiSelector<>(stage.theme(), List.of(Priority.values()),
            priorities.planting(), level -> text("priorities." + level.name()));
        var harvesting = new UiSelector<>(stage.theme(), List.of(Priority.values()),
            priorities.harvesting(), level -> text("priorities." + level.name()));
        Runnable save = () -> unit.add(new PrioritiesComponent(mining.value(), rest.value(), planting.value(), harvesting.value()));
        harvesting.onChange(save);
        planting.onChange(save);
        mining.onChange(save);
        rest.onChange(save);
        content.add(mining).width(132).height(34);
        content.add(planting).width(132).height(34);
        content.add(harvesting).width(132).height(34);
        content.add(rest).width(132).height(34).row();
    }
}
