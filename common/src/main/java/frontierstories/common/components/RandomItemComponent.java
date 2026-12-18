package frontierstories.common.components;

import frontierstories.common.Identifier;
import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Consumer;
import java.util.random.RandomGenerator;

public record RandomItemComponent(List<Choice> items, Float spawnChance) implements Component {
    public record Choice(Identifier id, float rate) {
        public Choice {
            if (id == null || !Float.isFinite(rate) || rate <= 0) throw new IllegalArgumentException("editor.invalidRate");
        }
    }

    public RandomItemComponent {
        items = List.copyOf(items);
        if (spawnChance == null) spawnChance = 100f;
        if (!Float.isFinite(spawnChance) || spawnChance < 0 || spawnChance > 100) {
            throw new IllegalArgumentException("editor.invalidChance");
        }
        var ids = new HashSet<Identifier>();
        for (var item : items) {
            if (!ids.add(item.id())) throw new IllegalArgumentException("editor.stale");
        }
    }

    public Identifier choose(RandomGenerator random) {
        double total = 0;
        for (var item : items) total += item.rate();
        double roll = random.nextDouble(total);
        for (var item : items) {
            roll -= item.rate();
            if (roll < 0) return item.id();
        }
        return items.getLast().id();
    }

    static Consumer<Entity> define(ComponentForm form, RandomItemComponent initial) {
        var chance = form.number("spawnChance (%)", initial == null ? 100f : initial.spawnChance());
        var ids = form.context().prototypes().itemIds();
        var rates = new ArrayList<ComponentForm.Field<Float>>();
        for (var id : ids) {
            var choice = initial == null ? null : initial.items.stream().filter(item -> item.id().equals(id)).findFirst().orElse(null);
            rates.add(form.itemRate(id.toString(), choice == null ? 1 : choice.rate(), choice != null));
        }
        return entity -> {
            var items = new ArrayList<Choice>();
            for (int i = 0; i < ids.size(); i++) {
                var rate = rates.get(i).value();
                if (rate != null) items.add(new Choice(ids.get(i), rate));
            }
            entity.add(new RandomItemComponent(items, chance.value()));
        };
    }
}
