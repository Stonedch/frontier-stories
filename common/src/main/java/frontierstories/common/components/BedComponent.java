package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.function.Consumer;

public record BedComponent() implements Component {
    static Consumer<Entity> define(ComponentForm form, BedComponent initial) {
        return entity -> entity.add(new BedComponent());
    }
}
