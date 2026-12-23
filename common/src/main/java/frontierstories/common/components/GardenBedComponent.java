package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.function.Consumer;

public record GardenBedComponent(String type) implements Component {
    public GardenBedComponent {
        type = type == null ? "" : type.strip();
    }

    public GardenBedComponent() {
        this("");
    }

    static Consumer<Entity> define(ComponentForm form, GardenBedComponent initial) {
        var type = form.text("type", initial == null ? "" : initial.type());
        return entity -> entity.add(new GardenBedComponent(type.value()));
    }
}
