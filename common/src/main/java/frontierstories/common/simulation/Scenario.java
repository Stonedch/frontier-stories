package frontierstories.common.simulation;

import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import frontierstories.common.Identifier;
import frontierstories.common.components.NameComponent;
import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.prototypes.PrototypeRegistry;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

public record Scenario(String name, String description, boolean developerOnly, List<Unit> units) {
    public record Unit(String prototype, String name, float x, float y) {
        public Unit {
            Identifier.parse(prototype);
            if (name.isBlank() || !Float.isFinite(x) || !Float.isFinite(y)) {
                throw new IllegalArgumentException("Invalid scenario unit: " + prototype);
            }
        }
    }

    public Scenario {
        if (name.isBlank()) throw new IllegalArgumentException("Missing scenario name");
        if (description == null || description.isBlank()) throw new IllegalArgumentException("Missing description: " + name);
        units = List.copyOf(units);
    }

    public static List<Scenario> load() {
        var stream = Scenario.class.getResourceAsStream("/data/scenarios.json");
        if (stream == null) throw new IllegalStateException("Missing data/scenarios.json");
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var gson = new GsonBuilder().setStrictness(Strictness.STRICT).create();
            var scenarios = gson.fromJson(reader, Scenario[].class);
            if (scenarios == null || scenarios.length == 0) throw new IllegalStateException("No scenarios defined");
            return List.of(scenarios);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    public void start(PrototypeRegistry prototypes, EntityRegistry entities, SquadRoster roster) {
        var squad = roster.squads().getFirst();
        if (units.size() > roster.capacity() - roster.size(squad)) {
            throw new IllegalArgumentException("Starting squad exceeds capacity: " + name);
        }
        for (var unit : units) {
            var entity = prototypes.spawn(Identifier.parse(unit.prototype()), entities, unit.x(), unit.y());
            if (entity == null) continue;
            entity.add(new NameComponent(unit.name()));
            if (!roster.recruit(entity, squad)) throw new IllegalStateException("Cannot recruit " + unit.name());
        }
    }
}
