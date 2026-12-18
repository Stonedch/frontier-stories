package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.List;
import java.util.function.Consumer;

public record WorkComponent(boolean enabled) implements Component {
    public static boolean isEnabled(Entity unit) {
        var work = unit.get(WorkComponent.class);
        return work != null && work.enabled();
    }

    static Consumer<Entity> define(ComponentForm form, WorkComponent initial) {
        var enabled = form.select("enabled", initial != null && initial.enabled(),
            List.of(false, true), Object::toString);
        return entity -> entity.add(new WorkComponent(enabled.value()));
    }
}
