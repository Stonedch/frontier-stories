package frontierstories.client.presentation.systems.time;

import com.badlogic.gdx.scenes.scene2d.ui.Table;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.PresentationSystem;
import frontierstories.client.ui.components.TimeControls;
import frontierstories.client.ui.components.TimeDisplay;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.GameClock;

public final class GameTimeSystem extends PresentationSystem {
    private final GameClock clock;

    private final Table panel = new Table();

    private TimeDisplay display;

    private TimeControls controls;

    private long displayedMinute = -1;

    public GameTimeSystem(PresentationContext context, GameClock clock) {
        super(context);
        this.clock = clock;
        rebuild();
    }

    public void rebuild() {
        clock.setSpeeds(context().stage().session().developer().speeds());
        panel.clearChildren();
        displayedMinute = -1;
        var theme = context().stage().theme();
        display = new TimeDisplay(theme);
        controls = new TimeControls(theme, clock.speeds(), clock::setSpeed);
        panel.add(controls).fillY().spaceRight(6);
        panel.add(display).fillY();
    }

    public Table panel() {
        return panel;
    }

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        if (displayedMinute != clock.elapsedMinutes()) {
            displayedMinute = clock.elapsedMinutes();
            display.setDate(clock.date());
        }
        controls.setSpeed(clock.speed());
    }

    @Override
    public void dispose() {
        panel.remove();
    }
}
