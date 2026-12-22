package frontierstories.common.simulation;

import frontierstories.common.components.NeedsComponent;
import frontierstories.common.config.GameClockSettings;
import frontierstories.common.ecs.Entity;

public final class NeedsSystem implements SimulationSystem {
    private final double secondsPerHour = new GameClockSettings().secondsPerHour;

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        if (!(delta > 0) || !Float.isFinite(delta)) return;
        double hours = delta / secondsPerHour;
        for (var entity : entities) {
            var needs = entity.get(NeedsComponent.class);
            if (needs == null) continue;
            var rest = entity.get(MovementSystem.Rest.class);
            var next = needs.advance(hours, rest != null && rest.lying(entity));
            if (next != needs) entity.add(next);
        }
    }
}
