package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.function.Consumer;

public record WanderingComponent() implements Component {
    static Consumer<Entity> define(ComponentForm form, WanderingComponent initial) {
        return entity -> entity.add(new WanderingComponent());
    }
}
