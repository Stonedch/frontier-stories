package frontierstories.client.ui.window;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.ui.components.SquadTabs;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.panel.Divider;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ConfirmationWindow;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.common.components.NameComponent;
import frontierstories.common.components.SquadComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.SquadRoster;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static frontierstories.client.localization.Localization.displayName;
import static frontierstories.client.localization.Localization.format;
import static frontierstories.client.localization.Localization.text;

public final class SquadsWindow extends ModalWindow {
    private final SquadSelection selection;

    private final SquadRoster roster;

    private final TextField name;

    private final UiButton create;

    private final UiButton rename;

    private final UiButton delete;

    private final UiLabel count;

    private final Table rows = new Table();

    private SquadComponent displayed;

    private final List<Entity> current = new ArrayList<>();

    private final List<NameComponent> names = new ArrayList<>();

    private List<Entity> units = List.of();

    private int revision = -1;

    public SquadsWindow(UiStage stage, SquadSelection selection) {
        super(stage, 470, text("squads.title"));
        this.selection = selection;
        roster = selection.roster();
        var theme = stage.theme();
        content.top();
        content.defaults().growX().space(8);
        var toolbar = new Table();
        count = new UiLabel("", theme.title, Align.left);
        create = new UiButton(text("squads.create"), theme.primary, () -> {
            if (roster.canCreate()) selection.activate(roster.create());
        });
        delete = new UiButton(text("squads.delete"), theme.danger, this::confirmDelete);
        toolbar.add(count).expandX().left();
        toolbar.add(create).size(100, 32).padRight(6);
        toolbar.add(delete).size(100, 32);
        content.add(toolbar).row();
        content.add(new SquadTabs(theme, selection)).minWidth(0).row();

        var editor = new Table();
        name = new TextField("", theme.textField);
        name.setTextFieldListener((field, key) -> {
            if (key == '\r' || key == '\n') rename();
        });
        rename = new UiButton(text("squads.rename"), theme.primary, this::rename);
        editor.add(name).minWidth(0).growX().height(34).padRight(6);
        editor.add(rename).size(100, 34);
        content.add(editor).row();
        content.add(new Divider(theme)).height(1).row();
        content.add(rows).row();
    }

    private void rename() {
        if (displayed != selection.active() || name.getText().isBlank()
                || name.getText().strip().equals(displayName(displayed.name()))) return;
        roster.rename(displayed, name.getText());
        stage.setKeyboardFocus(this);
    }

    private void confirmDelete() {
        var squad = selection.active();
        var question = format("squads.confirm", roster.squads().indexOf(squad) + 1);
        new ConfirmationWindow(stage, question, text("squads.delete"), () -> {
            var current = roster.squads().stream()
                .filter(item -> item.squadId().equals(squad.squadId())).findFirst();
            current.ifPresent(selection::delete);
        }).open();
    }

    @Override
    public void open() {
        if (getStage() == null) displayed = null;
        refresh();
        super.open();
    }

    @Override
    public void act(float delta) {
        refresh();
        super.act(delta);
    }

    private void refresh() {
        var active = selection.active();
        roster.collectUnits(current, active);
        if (active != displayed) name.setText(displayName(active.name()));
        rename.setDisabled(name.getText().isBlank() || name.getText().strip().equals(displayName(active.name())));
        if (revision == roster.revision() && displayed == active && units.equals(current) && namesUnchanged()) return;
        displayed = active;
        revision = roster.revision();
        units = List.copyOf(current);
        names.clear();
        int size = roster.size(active);
        count.setText(format("squads.count", roster.squads().size(), roster.maximum(), size, roster.capacity()));
        create.setDisabled(!roster.canCreate());
        delete.setDisabled(!roster.canDelete());
        rows.clearChildren();
        var theme = stage.theme();
        rows.add(new UiLabel(text("squads.unit"), theme.title, Align.left)).growX().left();
        rows.add(new UiLabel(text("unit.squad"), theme.title, Align.left)).growX().left();
        rows.add().width(68);
        rows.add().width(100).row();
        int number = 0;
        for (int i = 0; i < units.size(); i++) {
            var unit = units.get(i);
            var identity = unit.get(NameComponent.class);
            names.add(identity);
            var squad = unit.get(SquadComponent.class);
            boolean first = i == 0 || !Objects.equals(units.get(i - 1).get(SquadComponent.class), squad);
            boolean last = i + 1 == units.size() || !Objects.equals(units.get(i + 1).get(SquadComponent.class), squad);
            if (first) number = 0;
            var unitName = identity == null ? "-" : displayName(identity.nickname());
            var group = squad == null ? text("squads.free")
                : (roster.squads().indexOf(squad) + 1) + ". " + displayName(squad.name());
            cell(++number + ". " + unitName);
            cell(group);
            var arrows = new Table();
            if (squad != null) {
                arrows.add(arrow(unit, -1, first)).size(30).padRight(2);
                arrows.add(arrow(unit, 1, last)).size(30);
            }
            rows.add(arrows).padTop(4).padRight(6);
            boolean member = active.equals(squad);
            var action = new UiButton(text(member ? "squads.remove" : squad == null ? "squads.add" : "squads.move"),
                member ? theme.danger : theme.primary, () -> {
                    if (active != selection.active()) return;
                    if (member) {
                        new ConfirmationWindow(stage, text("squads.confirmDismiss"), text("squads.remove"), () -> {
                            if (active.equals(unit.get(SquadComponent.class))) roster.dismiss(unit);
                        }).open();
                    } else roster.assign(unit, active);
                });
            action.setDisabled(!member && size >= roster.capacity());
            rows.add(action).size(100, 30).padTop(4).row();
        }
    }

    private boolean namesUnchanged() {
        for (int i = 0; i < units.size(); i++) {
            if (names.get(i) != units.get(i).get(NameComponent.class)) return false;
        }
        return true;
    }

    private UiButton arrow(Entity unit, int step, boolean disabled) {
        var theme = stage.theme();
        var button = new UiButton("", theme.primary, disabled ? null : () -> roster.move(unit, step));
        button.clearChildren();
        var icon = new Image(step < 0 ? theme.arrowUp : theme.arrowDown);
        if (disabled) icon.getColor().a = 0.3f;
        button.add(icon).size(11, 8);
        return button;
    }

    private void cell(String value) {
        var label = new UiLabel(value, stage.theme().label, Align.left);
        label.setEllipsis(true);
        rows.add(label).minWidth(0).uniformX().growX().padRight(8).padTop(4);
    }
}
