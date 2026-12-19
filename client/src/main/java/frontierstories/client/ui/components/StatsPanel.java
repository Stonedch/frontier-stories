package frontierstories.client.ui.components;

import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.ui.kit.UiTheme;
import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.StatsComponent;
import frontierstories.common.config.StatDefinition;

public final class StatsPanel extends Table {
    private final SquadSelection selection;

    private final StatBlock ground;

    private final StatBlock space;

    private final Cell<StatBlock> details;

    public StatsPanel(UiTheme theme, SquadSelection selection) {
        this.selection = selection;
        ground = new StatBlock(theme, "stats.ground", StatDefinition.GROUND, this::select);
        space = new StatBlock(theme, "stats.space", StatDefinition.SPACE, this::select);
        var tabs = new Table();
        tabs.setTouchable(Touchable.enabled);
        tabs.defaults().minWidth(286).height(32).growX().space(4);
        tabs.add(ground.summary()).row();
        tabs.add(space.summary());
        add(tabs).bottom();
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
        var unit = selection.primary();
        return unit != null && unit.get(MovementComponent.class) != null;
    }

    @Override
    public void act(float delta) {
        if (available()) refresh();
        super.act(delta);
    }

    private void refresh() {
        var unit = selection.primary();
        var stats = StatsComponent.of(unit);
        ground.update(stats.groundSpeedLevel(), stats.groundSpeedXp());
        space.update(stats.spaceSpeedLevel(), stats.spaceSpeedXp());
    }
}
