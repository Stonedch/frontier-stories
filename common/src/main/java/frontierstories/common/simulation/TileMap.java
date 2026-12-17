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

        public float centerX() { return (x + 0.5f) * SIZE; }

        public float centerY() { return (y + 0.5f) * SIZE; }
    }

    public record Tile(Cell cell, Identifier id) {
        public Tile {
            Objects.requireNonNull(cell);
            Objects.requireNonNull(id);
        }
    }

    private final Map<Cell, Tile> tiles = new HashMap<>();

    private long revision;

    public long revision() { return revision; }

    public Collection<Tile> tiles() { return Collections.unmodifiableCollection(tiles.values()); }

    public Tile get(Cell cell) { return tiles.get(cell); }

    public double groundFraction(float x, float y, float endX, float endY) {
        if (tiles.isEmpty()) return 0;
        var start = Cell.at(x, y);
        var end = Cell.at(endX, endY);
        if (start.equals(end)) return tiles.containsKey(start) ? 1 : 0;
        double dx = (double) endX - x;
        double dy = (double) endY - y;
        double fraction = 0;
        // Most simulation steps touch at most four cells. For long jumps only inspect occupied cells.
        if (Math.abs((long) end.x() - start.x()) <= 1 && Math.abs((long) end.y() - start.y()) <= 1) {
            for (int i = 0; i <= Math.abs(end.x() - start.x()); i++) {
                for (int j = 0; j <= Math.abs(end.y() - start.y()); j++) {
                    var cell = new Cell(Math.min(start.x(), end.x()) + i, Math.min(start.y(), end.y()) + j);
                    if (tiles.containsKey(cell)) fraction += overlap(cell, x, y, dx, dy);
                }
            }
        } else {
            for (var cell : tiles.keySet()) fraction += overlap(cell, x, y, dx, dy);
        }
        return Math.min(1, fraction);
    }

    private static double overlap(Cell cell, double x, double y, double dx, double dy) {
        double left = (double) cell.x() * SIZE;
        double top = (double) cell.y() * SIZE;
        double enter = 0;
        double exit = 1;
        if (dx == 0) {
            if (x < left || x >= left + SIZE) return 0;
        } else {
            double a = (left - x) / dx;
            double b = (left + SIZE - x) / dx;
            enter = Math.max(enter, Math.min(a, b));
            exit = Math.min(exit, Math.max(a, b));
        }
        if (dy == 0) {
            if (y < top || y >= top + SIZE) return 0;
        } else {
            double a = (top - y) / dy;
            double b = (top + SIZE - y) / dy;
            enter = Math.max(enter, Math.min(a, b));
            exit = Math.min(exit, Math.max(a, b));
        }
        return Math.max(0, exit - enter);
    }

    public void put(Cell cell, Identifier id) {
        if (tiles.put(cell, new Tile(cell, id)) == null) revision++;
    }

    public void remove(Cell cell) {
        if (tiles.remove(cell) != null) revision++;
    }
}
