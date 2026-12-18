package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.List;
import java.util.function.Consumer;

public record PrioritiesComponent(Priority mineOre) implements Component {
    public enum Priority { OFF, LOW, NORMAL, HIGH }

    public PrioritiesComponent {
        if (mineOre == null) mineOre = Priority.OFF;
    }

    static Consumer<Entity> define(ComponentForm form, PrioritiesComponent initial) {
        var mining = form.select("mineOre", initial == null ? Priority.OFF : initial.mineOre(),
            List.of(Priority.values()), Priority::name);
        return entity -> entity.add(new PrioritiesComponent(mining.value()));
    }
}
