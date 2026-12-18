package frontierstories.common.simulation;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import frontierstories.common.Identifier;
import frontierstories.common.prototypes.PrototypeRegistry;
import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.simulation.TileMap.Cell;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

public record TileFragment(String key, String name, List<Entry> tiles, List<JsonObject> entities) {
    private static final Gson JSON = new Gson();

    public record Entry(int x, int y, String id) {
        public Entry {
            Identifier.parse(id);
        }
    }

    public TileFragment {
        key = key.strip();
        name = name == null || name.isBlank() ? null : name.strip();
        tiles = List.copyOf(tiles);
        entities = entities == null ? List.of() : List.copyOf(entities);
        if (key.isEmpty()) throw new IllegalArgumentException("Missing fragment key");
        var cells = new HashSet<Cell>();
        for (var tile : tiles) {
            if (!cells.add(new Cell(tile.x(), tile.y()))) throw new IllegalArgumentException("Duplicate cell");
        }
    }

    public static TileFragment from(String key, String name, TileMap map, EntityRegistry entities) {
        return new TileFragment(key, name, map.tiles().stream()
            .map(tile -> new Entry(tile.cell().x(), tile.cell().y(), tile.id().toString()))
            .sorted(Comparator.comparingInt(Entry::y).thenComparingInt(Entry::x)).toList(), GameState.captureEntities(entities));
    }

    public boolean matches(EntityRegistry registry) {
        return entities.equals(GameState.captureEntities(registry));
    }

    public void restore(GameState state) {
        restore(state, PrototypeRegistry.load());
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

    public static TileFragment read(Path file) throws IOException {
        return read(file, PrototypeRegistry.load());
    }

    public static TileFragment read(Path file, PrototypeRegistry prototypes) throws IOException {
        var fragment = JSON.fromJson(Files.readString(file), TileFragment.class);
        if (fragment == null) throw new IOException("Empty fragment");
        if (fragment.entities.isEmpty()) return fragment;
        var restored = new EntityRegistry();
        GameState.restoreEntities(restored, fragment.entities, prototypes);
        return new TileFragment(fragment.key, fragment.name, fragment.tiles, GameState.captureEntities(restored));
    }

    public void write(Path file) throws IOException {
        var directory = Files.createDirectories(file.toAbsolutePath().getParent());
        var temp = Files.createTempFile(directory, "fragment", ".tmp");
        try {
            Files.writeString(temp, JSON.toJson(this));
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
