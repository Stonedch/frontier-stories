package frontierstories.common.components;

import frontierstories.common.Identifier;
import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.function.Consumer;

public record DoorComponent(Identifier openingSprite, Identifier openSprite, Identifier closingSprite) implements Component {
    static Consumer<Entity> define(ComponentForm form, DoorComponent initial) {
        var sprites = form.context().sprites();
        var opening = form.optionalId("openingSprite", initial == null ? null : initial.openingSprite(), sprites);
        var open = form.optionalId("openSprite", initial == null ? null : initial.openSprite(), sprites);
        var closing = form.optionalId("closingSprite", initial == null ? null : initial.closingSprite(), sprites);
        return entity -> {
            if (opening.value() == null || open.value() == null || closing.value() == null) {
                throw new IllegalArgumentException("editor.emptySprite");
            }
            entity.add(new DoorComponent(opening.value(), open.value(), closing.value()));
        };
    }
}
