package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.List;
import java.util.function.Consumer;

public record PrioritiesComponent(Priority mineOre, Priority rest, Priority planting, Priority harvesting) implements Component {
    public enum Priority { OFF, LOW, NORMAL, HIGH }

    public static final PrioritiesComponent DEFAULT = new PrioritiesComponent(
        Priority.OFF, Priority.HIGH, Priority.NORMAL, Priority.NORMAL);

    public PrioritiesComponent {
        if (mineOre == null) mineOre = Priority.OFF;
        if (rest == null) rest = Priority.HIGH;
        if (planting == null) planting = Priority.NORMAL;
        if (harvesting == null) harvesting = Priority.NORMAL;
    }

    public static PrioritiesComponent of(Entity unit) {
        var priorities = unit.get(PrioritiesComponent.class);
        return priorities == null ? DEFAULT : priorities;
    }

    static Consumer<Entity> define(ComponentForm form, PrioritiesComponent initial) {
        var start = initial == null ? DEFAULT : initial;
        var mining = form.select("mineOre", start.mineOre(), List.of(Priority.values()), Priority::name);
        var rest = form.select("rest", start.rest(), List.of(Priority.values()), Priority::name);
        var planting = form.select("planting", start.planting(), List.of(Priority.values()), Priority::name);
        var harvesting = form.select("harvesting", start.harvesting(), List.of(Priority.values()), Priority::name);
        return entity -> entity.add(new PrioritiesComponent(mining.value(), rest.value(), planting.value(), harvesting.value()));
    }
}
