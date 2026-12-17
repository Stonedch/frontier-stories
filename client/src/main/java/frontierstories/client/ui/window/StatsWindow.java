package frontierstories.client.ui.window;

import frontierstories.client.input.SquadSelection;
import frontierstories.client.ui.components.StatBlock;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.panel.Divider;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.StatsComponent;
import frontierstories.common.config.StatDefinition;

import static frontierstories.client.localization.Localization.text;

public final class StatsWindow extends ModalWindow {
    private final SquadSelection selection;

    private final StatBlock ground;

    private final StatBlock space;

    public StatsWindow(UiStage stage, SquadSelection selection) {
        super(stage, 390, text("stats.title"));
        this.selection = selection;
        content.top().defaults().growX();
        ground = new StatBlock(stage.theme(), "stats.ground", StatDefinition.GROUND);
        content.add(ground).row();
        content.add(new Divider(stage.theme())).height(1).pad(10, 0, 10, 0).row();
        space = new StatBlock(stage.theme(), "stats.space", StatDefinition.SPACE);
        content.add(space).row();
    }

    public boolean available() {
        var unit = selection.primary();
        return unit != null && unit.get(MovementComponent.class) != null;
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
        var stats = StatsComponent.of(unit);
        ground.update(stats.groundSpeedLevel(), stats.groundSpeedXp());
        space.update(stats.spaceSpeedLevel(), stats.spaceSpeedXp());
    }
}
