package frontierstories.common.components;

import frontierstories.common.Identifier;
import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.function.Consumer;

public record OpenOnPassageComponent(Identifier openSprite) implements Component {
    static Consumer<Entity> define(ComponentForm form, OpenOnPassageComponent initial) {
        var sprite = form.optionalId("openSprite", initial == null ? null : initial.openSprite(), form.context().sprites());
        return entity -> {
            if (sprite.value() == null) throw new IllegalArgumentException("editor.emptySprite");
            entity.add(new OpenOnPassageComponent(sprite.value()));
        };
    }
}
