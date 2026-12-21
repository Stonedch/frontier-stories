package frontierstories.common.simulation;

import frontierstories.common.Identifier;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.config.WorldGeneration;
import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.prototypes.PrototypeRegistry;
import frontierstories.common.simulation.TileMap.Cell;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public final class WorldGenerator {
    private WorldGenerator() { }

    public static void generate(GameState state, PrototypeRegistry prototypes, int previousLimit) {
        generate(state, prototypes, previousLimit, List.of());
    }

    static void generate(GameState state, PrototypeRegistry prototypes, int previousLimit, List<Scenario.Unit> units) {
        var groups = WorldGeneration.load();
        var templates = loadTemplates(prototypes);
        var occupied = new HashSet<Cell>();
        for (var unit : units) occupied.add(Cell.at(unit.x(), unit.y()));
        for (var tile : state.tiles.tiles()) occupied.add(tile.cell());
        addEntities(occupied, state.entities);

        int limit = WorldBounds.CELL_LIMIT;
        long area = 4L * limit * limit - 4L * previousLimit * previousLimit;
        var free = new HashSet<Cell>();
        for (int y = -limit; y < limit; y++) {
            for (int x = -limit; x < limit; x++) {
                if (y >= -previousLimit && y < previousLimit && x >= -previousLimit && x < previousLimit) continue;
                free.add(new Cell(x, y));
            }
        }
        for (var cell : occupied) reserve(free, cell);

        for (var group : groups) {
            if (previousLimit > 0 && group.count() != null) continue;
            long remaining = group.limit(area);
            if (remaining == 0) continue;
            var choices = new ArrayList<Choice>();
            for (var template : templates) {
                if (group.keys().contains(template.key())) {
                    var cells = new HashSet<Cell>();
                    for (var tile : template.tiles()) cells.add(new Cell(tile.x(), tile.y()));
                    var entities = new EntityRegistry();
                    GameState.restoreEntities(entities, template.entities(), prototypes);
                    addEntities(cells, entities);
                    if (!cells.isEmpty()) choices.add(new Choice(template, List.copyOf(cells), new ArrayList<>(free)));
                }
            }
            while (remaining > 0 && !choices.isEmpty()) {
                int index = ThreadLocalRandom.current().nextInt(choices.size());
                var choice = choices.get(index);
                int cost = group.count() == null ? choice.cells.size() : 1;
                var origin = cost <= remaining ? choice.findOrigin(free) : null;
                if (origin == null) {
                    choices.remove(index);
                    continue;
                }
                choice.template.spawn(state.tiles, state.entities, origin, prototypes);
                for (var cell : choice.cells) reserve(free, origin.offset(cell.x(), cell.y()));
                remaining -= cost;
            }
            if (group.count() != null && remaining > 0) {
                throw new IllegalStateException("Cannot place " + remaining + " more templates for " + group.keys());
            }
        }
    }

    private static void reserve(Set<Cell> free, Cell cell) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                free.remove(cell.offset(dx, dy));
            }
        }
    }

    private record Choice(TileTemplate template, List<Cell> cells, ArrayList<Cell> candidates) {
        Cell findOrigin(Set<Cell> free) {
            var anchor = cells.getFirst();
            while (!candidates.isEmpty()) {
                int index = ThreadLocalRandom.current().nextInt(candidates.size());
                Collections.swap(candidates, index, candidates.size() - 1);
                var target = candidates.removeLast();
                if (!free.contains(target)) continue;
                var origin = target.offset(-anchor.x(), -anchor.y());
                if (cells.stream().allMatch(cell -> free.contains(origin.offset(cell.x(), cell.y())))) return origin;
            }
            return null;
        }
    }

    private static void addEntities(Set<Cell> cells, EntityRegistry entities) {
        for (var entity : entities.entities()) {
            var position = entity.get(TransformComponent.class);
            if (position != null) cells.add(Cell.at(position.x(), position.y()));
        }
    }

    private static List<TileTemplate> loadTemplates(PrototypeRegistry prototypes) {
        var templates = new ArrayList<TileTemplate>();
        var ids = prototypes.tiles().stream().map(tile -> tile.id()).toList();
        try (var files = Files.newDirectoryStream(TileTemplate.DIRECTORY, "*.json")) {
            for (var file : files) {
                try {
                    var template = TileTemplate.read(file, prototypes);
                    if (template.tiles().stream().allMatch(tile -> ids.contains(Identifier.parse(tile.id())))) {
                        templates.add(template);
                    }
                } catch (IOException | RuntimeException error) {
                    System.getLogger(WorldGenerator.class.getName()).log(System.Logger.Level.WARNING, file.toString(), error);
                }
            }
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
        return templates;
    }
}
