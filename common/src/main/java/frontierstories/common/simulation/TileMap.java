package frontierstories.common.simulation;

import frontierstories.common.Identifier;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class TileMap {
    public static final int SIZE = 32;

    public record Cell(int x, int y) {
        public static Cell at(float x, float y) {
            return new Cell((int) Math.floor(x / SIZE), (int) Math.floor(y / SIZE));
        }

        public Cell offset(int dx, int dy) {
            return new Cell(x + dx, y + dy);
        }
    }

    public record Tile(Cell cell, Identifier id) {
        public Tile {
            Objects.requireNonNull(cell);
            Objects.requireNonNull(id);
        }
    }

    private final Map<Cell, Tile> tiles = new HashMap<>();

    public Collection<Tile> tiles() { return Collections.unmodifiableCollection(tiles.values()); }

    public Tile get(Cell cell) { return tiles.get(cell); }

    public void put(Cell cell, Identifier id) { tiles.put(cell, new Tile(cell, id)); }

    public void remove(Cell cell) { tiles.remove(cell); }
}
