package frontierstories.client.presentation;

import frontierstories.common.ecs.System;

import java.util.Objects;

public abstract class PresentationSystem implements System {
    private final PresentationContext context;

    protected PresentationSystem(PresentationContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    protected final PresentationContext context() {
        return context;
    }
}
