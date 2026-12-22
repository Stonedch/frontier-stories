package frontierstories.common.components;

import frontierstories.common.Identifier;
import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public record NpcSpawnPointComponent(Identifier faction, List<Resident> residents) implements Component {
    public record Resident(Identifier prototype, int count) {
        public Resident {
            if (prototype == null || count <= 0) throw new IllegalArgumentException("Invalid NPC count for " + prototype);
        }
    }

    public NpcSpawnPointComponent {
        residents = List.copyOf(residents);
        if (faction == null || residents.isEmpty()) throw new IllegalArgumentException("Missing NPC faction or residents");
    }

    static Consumer<Entity> define(ComponentForm form, NpcSpawnPointComponent initial) {
        var prototypes = form.context().prototypes();
        var factions = prototypes.factionIds();
        var faction = form.select("faction", initial == null ? factions.getFirst() : initial.faction(), factions, Identifier::toString);
        var ids = prototypes.mobIds();
        var counts = new ArrayList<ComponentForm.Field<String>>();
        for (var id : ids) {
            int count = initial == null ? 0 : initial.residents.stream()
                .filter(resident -> resident.prototype().equals(id)).mapToInt(Resident::count).sum();
            counts.add(form.text(id.toString(), Integer.toString(count)));
        }
        return entity -> {
            var residents = new ArrayList<Resident>();
            for (int i = 0; i < ids.size(); i++) {
                int count = Integer.parseInt(counts.get(i).value());
                if (count != 0) residents.add(new Resident(ids.get(i), count));
            }
            entity.add(new NpcSpawnPointComponent(faction.value(), residents));
        };
    }
}
