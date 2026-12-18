package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.function.Consumer;

public record MineableComponent() implements Component {
    static Consumer<Entity> define(ComponentForm form, MineableComponent initial) {
        return entity -> entity.add(new MineableComponent());
    }
}
