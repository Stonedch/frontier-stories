package frontierstories.client.ui.window;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.FocusListener;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.localization.Localization;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.common.components.AppearanceComponent;
import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.NameComponent;
import frontierstories.common.components.SquadComponent;
import frontierstories.common.components.StatsComponent;
import frontierstories.common.ecs.Entity;

import static frontierstories.client.localization.Localization.text;

public final class UnitInfoWindow extends ModalWindow {
    private final SquadSelection selection;

    private final TextField name;

    private Entity displayedUnit;

    private final UiLabel skin;

    private final UiLabel sex;

    private final UiLabel squad;

    private final UiLabel groundSpeed;

    private final UiLabel spaceSpeed;

    private float lastGroundSpeed;

    private float lastSpaceSpeed;

    private final Image swatch = new Image();

    private AppearanceComponent appearance;

    public UnitInfoWindow(UiStage stage, SquadSelection selection) {
        super(stage, 300, text("unit.info"));
        this.selection = selection;
        content.top();
        name = new TextField("", stage.theme().textField);
        name.setMessageText("-");
        name.setAlignment(Align.right);
        name.setTextFieldListener((field, key) -> {
            if (key == '\r' || key == '\n') stage.setKeyboardFocus(this);
        });
        name.addListener(new FocusListener() {
            @Override
            public void keyboardFocusChanged(FocusEvent event, Actor actor, boolean focused) {
                if (!focused) commitName();
            }
        });
        var nameRow = new Table();
        nameRow.add(new UiLabel(text("unit.name"), stage.theme().title, Align.left)).padRight(12);
        nameRow.add(name).minWidth(0).grow();
        content.add(nameRow).growX().height(32).space(4).row();
        skin = row("unit.skinColor", swatch);
        sex = row("unit.sex", null);
        squad = row("unit.squad", null);
        groundSpeed = row("unit.groundSpeed", null);
        spaceSpeed = row("unit.spaceSpeed", null);
    }

    private UiLabel row(String key, Image icon) {
        var theme = stage.theme();
        var value = new UiLabel("-", theme.label, Align.right);
        value.setEllipsis(true);
        var row = new Table();
        row.add(new UiLabel(text(key), theme.title, Align.left)).padRight(12);
        if (icon != null) {
            row.add(icon).size(16).expandX().right().padRight(8);
            row.add(value).width(90);
        } else {
            row.add(value).minWidth(0).growX();
        }
        content.add(row).growX().height(28).space(4).row();
        return value;
    }

    public boolean available() {
        var unit = selection.primary();
        return unit != null && (unit.get(NameComponent.class) != null
            || unit.get(AppearanceComponent.class) != null || unit.get(SquadComponent.class) != null
            || unit.get(MovementComponent.class) != null);
    }

    @Override
    public void open() {
        if (!available()) return;
        refresh();
        super.open();
    }

    @Override
    public void act(float delta) {
        if (!available()) {
            requestClose();
            return;
        }
        refresh();
        super.act(delta);
    }

    private void commitName() {
        if (displayedUnit == null) return;
        var value = name.getText().strip();
        var current = displayedUnit.get(NameComponent.class);
        if (!value.isEmpty() && (current == null || !value.equals(current.nickname()))) {
            displayedUnit.add(new NameComponent(value));
        }
        var saved = displayedUnit.get(NameComponent.class);
        name.setText(saved == null ? "" : saved.nickname());
    }

    private void refresh() {
        var unit = selection.primary();
        if (unit != displayedUnit) {
            if (name.hasKeyboardFocus()) stage.setKeyboardFocus(this);
            displayedUnit = unit;
        }
        if (!name.hasKeyboardFocus()) {
            var identity = unit.get(NameComponent.class);
            name.setText(identity == null ? "" : identity.nickname());
        }
        var group = unit.get(SquadComponent.class);
        squad.setText(group == null ? "-" : group.name());
        var movement = unit.get(MovementComponent.class);
        var stats = StatsComponent.of(unit);
        float ground = movement == null ? 0 : stats.groundSpeed(movement);
        float space = movement == null ? 0 : stats.spaceSpeed(movement);
        if (ground != lastGroundSpeed || space != lastSpaceSpeed) {
            groundSpeed.setText(movement == null ? "-" : Localization.format("unit.speed", ground));
            spaceSpeed.setText(movement == null ? "-" : Localization.format("unit.speed", space));
            lastGroundSpeed = ground;
            lastSpaceSpeed = space;
        }
        var current = unit.get(AppearanceComponent.class);
        swatch.setVisible(current != null);
        if (current == appearance) return;
        appearance = current;
        if (current == null) {
            skin.setText("-");
            sex.setText("-");
            return;
        }
        var hex = "#%06X".formatted(current.skinRgb() & 0xFFFFFF);
        skin.setText(hex);
        swatch.setDrawable(stage.theme().swatch(hex));
        sex.setText(switch (current.bodyType()) {
            case MALE -> text("unit.male");
            case FEMALE -> text("unit.female");
        });
    }
}
