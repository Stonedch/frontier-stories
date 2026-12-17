package frontierstories.client.presentation.systems;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import frontierstories.common.components.LightComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.TileMap.Cell;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static frontierstories.client.presentation.systems.LightingSystem.BLOCK;
import static frontierstories.client.presentation.systems.LightingSystem.BLOCKS;
import static frontierstories.client.presentation.systems.LightingSystem.STEPS;
import static frontierstories.common.simulation.TileMap.SIZE;

final class LocalLighting {
    private record Source(float x, float y, LightComponent light) { }

    final Map<Cell, Color[]> colors = new HashMap<>();

    private List<Source> sources = List.of();

    private Set<Cell> walls = Set.of();

    private final Map<Source, List<Cell>> blockers = new HashMap<>();

    void update(Iterable<Entity> entities, Set<Cell> walls, Map<Cell, Color[]> base, boolean changed) {
        var current = new ArrayList<Source>();
        for (var entity : entities) {
            var light = entity.get(LightComponent.class);
            if (light == null || light.intensity() == 0) continue;
            var position = entity.get(TransformComponent.class);
            if (position != null) current.add(new Source(position.x(), position.y(), light));
        }
        if (!changed && sources.equals(current)) return;
        sources = current;
        this.walls = walls;
        colors.clear();
        blockers.clear();
        for (var source : sources) {
            var origin = Cell.at(source.x, source.y);
            blockers.put(source, walls.stream().filter(cell -> !cell.equals(origin) && nearby(source, cell)).toList());
            for (var entry : base.entrySet()) {
                var cell = entry.getKey();
                if (!nearby(source, cell)) continue;
                var previous = colors.getOrDefault(cell, entry.getValue());
                var result = previous;
                boolean floor = !walls.contains(cell);
                boolean left = floor && isFloor(cell.offset(-1, 0), base);
                boolean right = floor && isFloor(cell.offset(1, 0), base);
                boolean top = floor && isFloor(cell.offset(0, -1), base);
                boolean bottom = floor && isFloor(cell.offset(0, 1), base);
                for (int i = 0; i < BLOCKS * BLOCKS; i++) {
                    float x = coordinate(cell.x(), i % BLOCKS, left, right);
                    float y = coordinate(cell.y(), i / BLOCKS, top, bottom);
                    var original = previous.length == 1 ? previous[0] : previous[i];
                    var lit = illuminate(source, x, y, cell, original);
                    if (lit == original) continue;
                    if (result == previous) {
                        result = Arrays.copyOf(previous, BLOCKS * BLOCKS);
                        if (previous.length == 1) Arrays.fill(result, previous[0]);
                    }
                    result[i] = lit;
                }
                if (result != previous) colors.put(cell, result);
            }
        }
    }

    private boolean isFloor(Cell cell, Map<Cell, Color[]> base) {
        return base.containsKey(cell) && !walls.contains(cell);
    }

    // Both floor tiles sample their common edge before brightness is quantized.
    private static float coordinate(int cell, int index, boolean before, boolean after) {
        float start = cell * (float) SIZE;
        if (index == 0 && before) return start;
        if (index == BLOCKS - 1 && after) return start + SIZE;
        return start + (index + 0.5f) * BLOCK;
    }

    private static boolean nearby(Source source, Cell cell) {
        float dx = Math.max(0, Math.abs(cell.centerX() - source.x) - SIZE / 2f);
        float dy = Math.max(0, Math.abs(cell.centerY() - source.y) - SIZE / 2f);
        return Math.hypot(dx, dy) < source.light.radius();
    }

    float shadowDirection(float x, float y, Vector2 direction) {
        var cell = Cell.at(x, y);
        float strongest = 0;
        for (var source : sources) {
            if (source.x == x && source.y == y) continue;
            var light = illuminate(source, x, y, cell, Color.BLACK);
            float brightness = Math.max(light.r, Math.max(light.g, light.b));
            if (brightness <= strongest) continue;
            strongest = brightness;
            direction.set(x - source.x, y - source.y).nor();
        }
        return strongest;
    }

    Color sample(float x, float y, Cell cell, Color base) {
        for (var source : sources) base = illuminate(source, x, y, cell, base);
        return base;
    }

    private Color illuminate(Source source, float x, float y, Cell cell, Color base) {
        float dx = x - source.x;
        float dy = y - source.y;
        float distance = (float) Math.hypot(dx, dy);
        float falloff = 1 - distance / source.light.radius();
        if (falloff <= 0) return base;
        float strength = Math.min(1, source.light.intensity() * falloff * falloff);
        float entry = 1;
        for (var wall : blockers.get(source)) {
            float hit = entryFraction(source, dx, dy, wall);
            if (hit >= 1) continue;
            if (!walls.contains(cell)) return base;
            // A ray may cross a sprite seam while still inside the same wall surface.
            if (Math.abs(cell.x() - wall.x()) + Math.abs(cell.y() - wall.y()) > 1) return base;
            entry = Math.min(entry, hit);
        }
        // Attenuate once from the first surface hit, regardless of the number of tiles touched.
        strength *= Math.max(0, 1 - distance * (1 - entry) / SIZE);
        strength = (float) Math.round(strength * STEPS) / STEPS;
        if (strength == 0) return base;
        int rgb = source.light.rgb();
        return new Color(Math.min(1, base.r + (rgb >> 16 & 255) * strength / 255),
            Math.min(1, base.g + (rgb >> 8 & 255) * strength / 255),
            Math.min(1, base.b + (rgb & 255) * strength / 255), 1);
    }

    private static float entryFraction(Source source, float dx, float dy, Cell wall) {
        float left = wall.centerX() - SIZE / 2f - source.x;
        float top = wall.centerY() - SIZE / 2f - source.y;
        if (dx == 0 && (left > 0 || left + SIZE < 0)) return 1;
        if (dy == 0 && (top > 0 || top + SIZE < 0)) return 1;
        float nearX = dx == 0 ? 0 : (dx > 0 ? left : left + SIZE) / dx;
        float nearY = dy == 0 ? 0 : (dy > 0 ? top : top + SIZE) / dy;
        float farX = dx == 0 ? 1 : (dx > 0 ? left + SIZE : left) / dx;
        float farY = dy == 0 ? 1 : (dy > 0 ? top + SIZE : top) / dy;
        float entry = Math.max(0, Math.max(nearX, nearY));
        float exit = Math.min(farX, farY);
        return exit > 0 && entry <= exit ? entry : 1;
    }
}
