package frontierstories.common.simulation;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import frontierstories.common.Identifier;
import frontierstories.common.prototypes.PrototypeRegistry;
import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.simulation.TileMap.Cell;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public record TileTemplate(String key, String name, List<Entry> tiles, List<JsonObject> entities) {
    private static final Gson JSON = new Gson();

    public static final Path DIRECTORY = Path.of(System.getProperty("user.home"), ".frontier-stories", "templates");

    public static void installDefaults() throws IOException {
        try (var index = TileTemplate.class.getResourceAsStream("/data/templates/index.txt")) {
            if (index == null) throw new IOException("Missing template index");
            var reader = new BufferedReader(new InputStreamReader(index, StandardCharsets.UTF_8));
            Files.createDirectories(DIRECTORY);
            for (String file; (file = reader.readLine()) != null;) {
                var target = DIRECTORY.resolve(file);
                if (Files.exists(target)) continue;
                try (var source = TileTemplate.class.getResourceAsStream("/data/templates/" + file)) {
                    if (source == null) throw new IOException("Missing template: " + file);
                    Files.copy(source, target);
                }
            }
        }
    }

    public record Area(Cell first, Cell last) {
        public static Area between(Cell a, Cell b) {
            return new Area(new Cell(Math.min(a.x(), b.x()), Math.min(a.y(), b.y())),
                new Cell(Math.max(a.x(), b.x()), Math.max(a.y(), b.y())));
        }

        private boolean contains(Cell cell) {
            return cell.x() >= first.x() && cell.x() <= last.x() && cell.y() >= first.y() && cell.y() <= last.y();
        }

        public Draft capture(TileMap map, EntityRegistry registry) {
            var entries = new ArrayList<Entry>();
            for (var tile : map.tiles()) {
                var cell = tile.cell();
                if (contains(cell)) entries.add(new Entry(cell.x() - first.x(), cell.y() - first.y(), tile.id().toString()));
            }
            var copies = new EntityRegistry();
            for (var entity : registry.entities()) {
                var position = entity.get(TransformComponent.class);
                if (position == null || !contains(Cell.at(position.x(), position.y()))) continue;
                var copy = GameState.duplicate(entity, copies, position.x(), position.y());
                copy.add(new TransformComponent(position.x() - first.x() * TileMap.SIZE,
                    position.y() - first.y() * TileMap.SIZE, position.direction()));
            }
            return new Draft(List.copyOf(entries), GameState.captureEntities(copies));
        }
    }

    public record Draft(List<Entry> tiles, List<JsonObject> entities) {
        public void save(Path file, String key, String name) throws IOException {
            var template = new TileTemplate(key, name, tiles, entities);
            var directory = Files.createDirectories(file.getParent());
            var temp = Files.createTempFile(directory, "template", ".tmp");
            try {
                Files.writeString(temp, JSON.toJson(template));
                Files.move(temp, file);
            } finally {
                Files.deleteIfExists(temp);
            }
        }
    }

    public record Entry(int x, int y, String id) {
        public Entry {
            Identifier.parse(id);
        }
    }

    public TileTemplate {
        key = key.strip();
        name = name == null || name.isBlank() ? null : name.strip();
        tiles = List.copyOf(tiles);
        entities = entities == null ? List.of() : List.copyOf(entities);
        if (key.isEmpty()) throw new IllegalArgumentException("Missing template key");
        var cells = new HashSet<Cell>();
        for (var tile : tiles) {
            if (!cells.add(new Cell(tile.x(), tile.y()))) throw new IllegalArgumentException("Duplicate cell");
        }
    }

    public void restore(GameState state, PrototypeRegistry prototypes) {
        spawn(state.tiles, state.entities, new Cell(0, 0), prototypes, false);
    }

    public void spawn(TileMap map, EntityRegistry registry, Cell origin, PrototypeRegistry prototypes) {
        spawn(map, registry, origin, prototypes == null ? PrototypeRegistry.load() : prototypes, prototypes != null);
    }

    public void spawn(TileMap map, EntityRegistry registry, Cell origin, PrototypeRegistry prototypes, boolean resolveItems) {
        var copies = new EntityRegistry();
        GameState.restoreEntities(copies, entities, prototypes);
        for (var entity : copies.entities()) {
            var position = entity.get(TransformComponent.class);
            if (position == null) continue;
            entity.add(new TransformComponent(position.x() + origin.x() * (float) TileMap.SIZE,
                position.y() + origin.y() * (float) TileMap.SIZE, position.direction()));
        }
        place(map, origin);
        for (var entity : copies.entities()) {
            registry.restoreEntity(entity);
            if (resolveItems) prototypes.resolveItem(entity, registry);
        }
    }

    public void place(TileMap map, Cell origin) {
        for (var tile : tiles) map.put(origin.offset(tile.x(), tile.y()), Identifier.parse(tile.id()));
    }

    public static TileTemplate read(Path file) throws IOException {
        return read(file, PrototypeRegistry.load());
    }

    public static TileTemplate read(Path file, PrototypeRegistry prototypes) throws IOException {
        var template = JSON.fromJson(Files.readString(file), TileTemplate.class);
        if (template == null) throw new IOException("Empty template");
        if (template.entities.isEmpty()) return template;
        var restored = new EntityRegistry();
        GameState.restoreEntities(restored, template.entities, prototypes);
        return new TileTemplate(template.key, template.name, template.tiles, GameState.captureEntities(restored));
    }

}
