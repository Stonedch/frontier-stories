package frontierstories.common.simulation;

import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import frontierstories.common.Identifier;
import frontierstories.common.components.FactionComponent;
import frontierstories.common.components.NameComponent;
import frontierstories.common.components.NpcSpawnPointComponent;
import frontierstories.common.components.PlayerSpawnPointComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.components.WorkComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.prototypes.PrototypeRegistry;
import frontierstories.common.simulation.TileMap.Cell;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public record Scenario(String name, String description, boolean developerOnly, boolean skipWorldGeneration, List<Unit> units) {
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

    TransformComponent start(PrototypeRegistry prototypes, GameState state) {
        var roster = state.roster;
        var squad = roster.squads().getFirst();
        if (units.size() > roster.capacity() - roster.size(squad)) {
            throw new IllegalArgumentException("Starting squad exceeds capacity: " + name);
        }
        var markers = new ArrayList<Entity>();
        TransformComponent point = null;
        for (var entity : state.entities.entities()) {
            var marker = entity.get(PlayerSpawnPointComponent.class);
            if (marker == null) continue;
            markers.add(entity);
            if (point == null && name.equals(marker.scenario())) point = entity.get(TransformComponent.class);
        }
        var cells = point == null ? List.<Cell>of() : spawnCells(state, point, units.size());
        var playerFaction = prototypes.faction(PrototypeRegistry.FactionPrototype.PLAYER);
        for (int i = 0; i < units.size(); i++) {
            var unit = units.get(i);
            float x = point == null ? unit.x() : cells.get(i).centerX();
            float y = point == null ? unit.y() : cells.get(i).centerY();
            var entity = prototypes.spawn(Identifier.parse(unit.prototype()), state.entities, x, y);
            if (entity == null) throw new IllegalStateException("Cannot spawn " + unit.prototype());
            entity.add(new NameComponent(unit.name()));
            entity.add(new FactionComponent(playerFaction.id()));
            entity.add(new WorkComponent(false));
            if (!roster.recruit(entity, squad)) throw new IllegalStateException("Cannot recruit " + unit.name());
        }
        markers.forEach(state.entities::removeEntity);
        return point;
    }

    static void spawnResidents(PrototypeRegistry prototypes, GameState state) {
        var markers = new ArrayList<Entity>();
        for (var entity : state.entities.entities()) {
            if (entity.get(NpcSpawnPointComponent.class) != null) markers.add(entity);
        }
        for (var marker : markers) {
            var spawn = marker.get(NpcSpawnPointComponent.class);
            var point = marker.get(TransformComponent.class);
            if (point == null) throw new IllegalStateException("Missing NPC spawn position");
            var faction = prototypes.faction(spawn.faction());
            int count = 0;
            for (var resident : spawn.residents()) count = Math.addExact(count, resident.count());
            state.entities.removeEntity(marker);
            var cells = spawnCells(state, point, count).iterator();
            for (var resident : spawn.residents()) {
                for (int i = 0; i < resident.count(); i++) {
                    var cell = cells.next();
                    var npc = prototypes.spawn(resident.prototype(), state.entities, cell.centerX(), cell.centerY());
                    npc.add(new FactionComponent(faction.id()));
                }
            }
        }
    }

    private static List<Cell> spawnCells(GameState state, TransformComponent point, int count) {
        var occupied = new HashSet<Cell>();
        for (var entity : state.entities.entities()) {
            if (entity.get(PlayerSpawnPointComponent.class) != null) continue;
            var position = entity.get(TransformComponent.class);
            if (position != null) occupied.add(Cell.at(position.x(), position.y()));
        }
        var origin = Cell.at(point.x(), point.y());
        boolean onFloor = state.tiles.get(origin) != null;
        var pending = new ArrayDeque<Cell>();
        var seen = new HashSet<Cell>();
        var cells = new ArrayList<Cell>();
        pending.add(origin);
        seen.add(origin);
        while (!pending.isEmpty() && cells.size() < count) {
            var cell = pending.remove();
            if (!WorldBounds.contains(cell) || onFloor && state.tiles.get(cell) == null) continue;
            if (!occupied.contains(cell)) cells.add(cell);
            for (var next : List.of(cell.offset(1, 0), cell.offset(-1, 0), cell.offset(0, 1), cell.offset(0, -1))) {
                if (seen.add(next)) pending.add(next);
            }
        }
        if (cells.size() < count) throw new IllegalStateException("Not enough free spawn cells near " + origin);
        return cells;
    }
}
