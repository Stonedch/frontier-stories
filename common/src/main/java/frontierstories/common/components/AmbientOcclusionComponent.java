package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.function.Consumer;

public record AmbientOcclusionComponent() implements Component {
    static Consumer<Entity> define(ComponentForm form, AmbientOcclusionComponent initial) {
        return entity -> entity.add(new AmbientOcclusionComponent());
    }
}
