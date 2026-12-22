package frontierstories.client.ui.components;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.FocusListener;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.localization.Localization;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.common.components.AppearanceComponent;
import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.NameComponent;
import frontierstories.common.components.SquadComponent;
import frontierstories.common.components.StatsComponent;
import frontierstories.common.ecs.Entity;

import static frontierstories.client.localization.Localization.text;

public final class UnitInfoPanel extends Table {
    private final UiStage stage;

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

    public UnitInfoPanel(UiStage stage, SquadSelection selection) {
        this.stage = stage;
        this.selection = selection;
        setBackground(stage.theme().panel);
        setTouchable(Touchable.enabled);
        pad(16);
        defaults().size(254, 28).space(6);
        var nameStyle = new TextField.TextFieldStyle(stage.theme().textField);
        nameStyle.background = new BaseDrawable();
        nameStyle.focusedBackground = stage.theme().header;
        name = new TextField("", nameStyle);
        name.setMessageText("-");
        name.setAlignment(Align.right);
        name.setTextFieldListener((field, key) -> {
            if (key == '\r' || key == '\n') stage.setKeyboardFocus(null);
        });
        name.addListener(new FocusListener() {
            @Override
            public void keyboardFocusChanged(FocusEvent event, Actor actor, boolean focused) {
                if (!focused) commitName();
            }
        });
        var nameRow = new Table();
        nameRow.add(new UiLabel(text("unit.name"), stage.theme().title, Align.left)).padRight(12);
        nameRow.add(name).size(160, 24).expandX().right();
        add(nameRow).row();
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
        add(row).row();
        return value;
    }

    public boolean available() {
        var unit = selection.primary();
        return unit != null && (unit.get(NameComponent.class) != null
            || unit.get(AppearanceComponent.class) != null || unit.get(SquadComponent.class) != null
            || unit.get(MovementComponent.class) != null);
    }

    @Override
    public void act(float delta) {
        if (available()) refresh();
        super.act(delta);
    }

    private void commitName() {
        if (displayedUnit == null) return;
        var value = name.getText().strip();
        var current = displayedUnit.get(NameComponent.class);
        if (!value.isEmpty() && (current == null || !value.equals(Localization.displayName(current.nickname())))) {
            displayedUnit.add(new NameComponent(value));
        }
        var saved = displayedUnit.get(NameComponent.class);
        name.setText(saved == null ? "" : Localization.displayName(saved.nickname()));
    }

    private void refresh() {
        var unit = selection.primary();
        if (unit != displayedUnit) {
            if (name.hasKeyboardFocus()) stage.setKeyboardFocus(null);
            displayedUnit = unit;
        }
        if (!name.hasKeyboardFocus()) {
            var identity = unit.get(NameComponent.class);
            name.setText(identity == null ? "" : Localization.displayName(identity.nickname()));
        }
        var group = unit.get(SquadComponent.class);
        squad.setText(group == null ? "-" : Localization.displayName(group.name()));
        var movement = unit.get(MovementComponent.class);
        var stats = StatsComponent.of(unit);
        float statMultiplier = StatsComponent.statMultiplier(unit);
        float ground = movement == null ? 0 : stats.groundSpeed(movement, statMultiplier);
        float space = movement == null ? 0 : stats.spaceSpeed(movement, statMultiplier);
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
