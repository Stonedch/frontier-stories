package frontierstories.client.ui.components;

import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.StatsComponent;
import frontierstories.common.config.StatDefinition;

public final class StatsPanel extends Table {
    private final SquadSelection selection;

    private final UnitInfoPanel info;

    private final Table tabs = new Table();

    private final Cell<Table> movements;

    private final StatBlock ground;

    private final StatBlock space;

    private final Cell<StatBlock> details;

    public StatsPanel(UiStage stage, SquadSelection selection) {
        this.selection = selection;
        var theme = stage.theme();
        info = new UnitInfoPanel(stage, selection);
        add(info).bottom();
        ground = new StatBlock(theme, "stats.ground", StatDefinition.GROUND, selection, this::select);
        space = new StatBlock(theme, "stats.space", StatDefinition.SPACE, selection, this::select);
        tabs.setTouchable(Touchable.enabled);
        var needs = new NeedsPanel(theme, selection, NeedsPanel.View.ALL);
        needs.setBackground(theme.panel);
        needs.pad(8);
        tabs.add(needs).growX().row();
        tabs.defaults().minWidth(286).height(32).growX().space(4);
        tabs.add(ground.summary()).row();
        tabs.add(space.summary());
        movements = add((Table) null).bottom();
        details = add((StatBlock) null).bottom();
    }

    void select(StatBlock stat) {
        if (details.getActor() == stat) stat = null;
        ground.summary().setChecked(stat == ground);
        space.summary().setChecked(stat == space);
        details.setActor(stat);
        details.width(stat == null ? 0 : 312).padLeft(stat == null ? 0 : 6);
        invalidateHierarchy();
    }

    public boolean available() {
        return info.available();
    }

    @Override
    public void act(float delta) {
        var unit = selection.primary();
        boolean moving = unit != null && unit.get(MovementComponent.class) != null;
        if (moving != (movements.getActor() != null)) {
            movements.setActor(moving ? tabs : null);
            movements.padLeft(moving ? 6 : 0);
            select(null);
        }
        if (moving) refresh();
        super.act(delta);
    }

    private void refresh() {
        var unit = selection.primary();
        var stats = StatsComponent.of(unit);
        float multiplier = StatsComponent.statMultiplier(unit);
        ground.update(stats.groundSpeedLevel(), stats.groundSpeedXp(), multiplier);
        space.update(stats.spaceSpeedLevel(), stats.spaceSpeedXp(), multiplier);
    }
}
