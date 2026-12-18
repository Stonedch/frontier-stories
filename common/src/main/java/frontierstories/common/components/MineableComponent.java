package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.UUID;
import java.util.function.Consumer;

public record MineableComponent(UUID orderedBy) implements Component {
    public MineableComponent() {
        this(null);
    }

    static Consumer<Entity> define(ComponentForm form, MineableComponent initial) {
        return entity -> {
            if (initial == null) entity.add(new MineableComponent());
        };
    }
}
