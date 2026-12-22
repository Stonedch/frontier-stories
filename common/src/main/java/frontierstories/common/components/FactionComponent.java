package frontierstories.common.components;

import frontierstories.common.Identifier;
import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.function.Consumer;

public record FactionComponent(Identifier faction) implements Component {
    static Consumer<Entity> define(ComponentForm form, FactionComponent initial) {
        var choices = form.context().prototypes().factionIds();
        var faction = form.select("faction", initial == null ? choices.getFirst() : initial.faction(), choices, Identifier::toString);
        return entity -> entity.add(new FactionComponent(faction.value()));
    }
}
