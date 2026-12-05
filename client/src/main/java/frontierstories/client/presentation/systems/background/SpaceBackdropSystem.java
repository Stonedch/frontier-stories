package frontierstories.client.presentation.systems.background;

import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.PresentationSystem;
import frontierstories.client.presentation.systems.background.render.SpaceBackdrop;
import frontierstories.common.ecs.Entity;

public final class SpaceBackdropSystem extends PresentationSystem {
    private final SpaceBackdrop backdrop;
    private double elapsedSeconds;

    public SpaceBackdropSystem(PresentationContext context) {
        super(context);
        backdrop = SpaceBackdrop.load();
    }

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        elapsedSeconds += delta;
        backdrop.draw(context().viewport(), elapsedSeconds);
    }

    @Override
    public void dispose() {
        backdrop.dispose();
    }
}
