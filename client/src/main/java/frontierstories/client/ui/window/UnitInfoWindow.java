package frontierstories.client.ui.window;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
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

import static frontierstories.client.localization.Localization.text;

public final class UnitInfoWindow extends ModalWindow {
    private final SquadSelection selection;

    private final UiLabel name;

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
        name = row("unit.name", null);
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

    private void refresh() {
        var unit = selection.primary();
        var identity = unit.get(NameComponent.class);
        var group = unit.get(SquadComponent.class);
        name.setText(identity == null ? "-" : identity.nickname());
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
