package frontierstories.client.presentation.systems.background;

import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.PresentationSystem;
import frontierstories.client.presentation.systems.background.render.SpaceBackdrop;
import frontierstories.common.ecs.Entity;

public final class SpaceBackdropSystem extends PresentationSystem {
    private final SpaceBackdrop backdrop;

    public SpaceBackdropSystem(PresentationContext context, SpaceBackdrop backdrop) {
        super(context);
        this.backdrop = backdrop;
    }

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        boolean animated = context().stage().session().graphics().backgroundAnimation;
        backdrop.draw(context().viewport(), animated);
    }

    @Override
    public void dispose() {
        backdrop.dispose();
    }
}
