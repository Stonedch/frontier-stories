package frontierstories.common.simulation;

import frontierstories.common.components.CollisionComponent;
import frontierstories.common.components.DoorComponent;
import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.MovementComponent.Target;
import frontierstories.common.components.OpenOnPassageComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.TileMap.Cell;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.WeakHashMap;

public final class MovementCollision {
    public static final float UNIT_HALF_SIZE = TileMap.SIZE / 4f;

    private record Obstacle(Entity entity, float left, float top, float right, float bottom) { }

    private final List<Obstacle> obstacles = new ArrayList<>();

    private record Route(TileMap tiles, long revision, Target start, Target goal, List<Target> points) { }

    private final WeakHashMap<Entity, Route> routes = new WeakHashMap<>();

    private ObstacleTree index;

    private final HashMap<Entity, Obstacle> wanderObstacles = new HashMap<>();

    public void refresh(Iterable<Entity> entities) {
        refresh(entities, false);
    }

    void refresh(Iterable<Entity> entities, boolean includeWandering) {
        int count = 0;
        wanderObstacles.clear();
        for (var entity : entities) {
            var collision = entity.get(CollisionComponent.class);
            var position = entity.get(TransformComponent.class);
            if (position == null) continue;
            if (collision == null) {
                if (includeWandering) updateWanderObstacle(entity, position);
                continue;
            }
            float w = collision.width() / 2 + UNIT_HALF_SIZE;
            float h = collision.height() / 2 + UNIT_HALF_SIZE;
            var box = new Obstacle(entity, position.x() - w, position.y() - h, position.x() + w, position.y() + h);
            if (count == obstacles.size()) {
                obstacles.add(box);
                index = null;
            } else if (!obstacles.get(count).equals(box)) {
                obstacles.set(count, box);
                index = null;
            }
            count++;
        }
        if (count < obstacles.size()) {
            obstacles.subList(count, obstacles.size()).clear();
            index = null;
        }
        if (index == null) routes.clear();
    }

    void updateWanderObstacle(Entity entity, TransformComponent position) {
        if (entity.get(CollisionComponent.class) != null || entity.get(OpenOnPassageComponent.class) != null
                || entity.get(DoorComponent.class) != null) return;
        float half = entity.get(MovementComponent.class) == null ? TileMap.SIZE / 2f : UNIT_HALF_SIZE;
        float extent = half + UNIT_HALF_SIZE;
        wanderObstacles.put(entity, new Obstacle(entity, position.x() - extent, position.y() - extent,
            position.x() + extent, position.y() + extent));
    }

    boolean canWander(TileMap tiles, Entity unit, Target from, Target to) {
        return walkable(tiles, unit, from, to)
            && allowedFraction(unit, from.x(), from.y(), to.x(), to.y(), wanderObstacles.values(), true) == 1;
    }

    private record Step(Target point, Step previous, double cost, double estimate) { }

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    public List<Target> path(TileMap tiles, Entity unit, Target start, Target goal) {
        var cached = routes.get(unit);
        if (cached != null && cached.tiles == tiles && cached.revision == tiles.revision()
                && cached.start.equals(start) && cached.goal.equals(goal)) return cached.points;
        if (index == null) index = new ObstacleTree(new ArrayList<>(obstacles));
        var points = List.copyOf(findPath(tiles, unit, start, goal));
        routes.put(unit, new Route(tiles, tiles.revision(), start, goal, points));
        return points;
    }

    private List<Target> findPath(TileMap tiles, Entity unit, Target start, Target goal) {
        if (inside(unit, goal)) return List.of();
        if (tiles.get(Cell.at(start.x(), start.y())) != null && tiles.get(Cell.at(goal.x(), goal.y())) != null) {
            var grounded = groundPath(tiles, unit, start, goal);
            if (!grounded.isEmpty()) return grounded;
        }
        return unrestrictedPath(unit, start, goal);
    }

    private List<Target> groundPath(TileMap tiles, Entity unit, Target start, Target goal) {
        if (walkable(tiles, unit, start, goal)) return List.of(goal);
        var origin = Cell.at(start.x(), start.y());
        var center = new Target(origin.centerX(), origin.centerY());
        if (!visible(unit, start, center)) return List.of();
        var open = new PriorityQueue<>(Comparator.comparingDouble(Step::estimate));
        var best = new HashMap<Cell, Step>();
        var first = new Step(start, null, 0, distance(start, goal));
        var initial = start.equals(center) ? first : new Step(center, first, distance(start, center),
            distance(start, center) + distance(center, goal));
        best.put(origin, initial);
        open.add(initial);
        while (!open.isEmpty()) {
            var current = open.remove();
            var cell = Cell.at(current.point.x(), current.point.y());
            if (best.get(cell) != current) continue;
            if (walkable(tiles, unit, current.point, goal)) {
                while (current.previous != null && walkable(tiles, unit, current.previous.point, goal)) {
                    current = current.previous;
                }
                return route(current, goal);
            }
            for (var side : SIDES) {
                var neighbor = cell.offset(side[0], side[1]);
                if (tiles.get(neighbor) == null) continue;
                var point = new Target(neighbor.centerX(), neighbor.centerY());
                if (!visible(unit, current.point, point)) continue;
                // Skip unnecessary tile centers only if the entire shortcut stays on the floor.
                var parent = current.previous != null && walkable(tiles, unit, current.previous.point, point)
                    ? current.previous : current;
                double cost = parent.cost + distance(parent.point, point);
                var known = best.get(neighbor);
                if (known != null && known.cost <= cost) continue;
                var step = new Step(point, parent, cost, cost + distance(point, goal));
                best.put(neighbor, step);
                open.add(step);
            }
        }
        return List.of();
    }

    boolean walkable(TileMap tiles, Entity unit, Target from, Target to) {
        return tiles.covers(from.x(), from.y(), to.x(), to.y()) && visible(unit, from, to);
    }

    private record Search(Step step, ObstacleTree region, double estimate) {
        Search(Step step, ObstacleTree region, Target goal) {
            this(step, region, step.cost + region.distanceTo(step.point) + region.distanceTo(goal));
        }
    }

    // A shortest detour around rectangular obstacles turns only at exposed corners.
    private List<Target> unrestrictedPath(Entity unit, Target start, Target goal) {
        if (visible(unit, start, goal)) return List.of(goal);
        var corners = new HashMap<ObstacleTree, List<Target>>();
        var open = new PriorityQueue<>(Comparator.comparingDouble(Search::estimate));
        var best = new HashMap<Target, Step>();
        var first = new Step(start, null, 0, distance(start, goal));
        open.add(new Search(first, index, goal));
        best.put(start, first);
        while (!open.isEmpty()) {
            var search = open.remove();
            var current = search.step;
            if (best.get(current.point) != current) continue;
            var region = search.region;
            if (region == null) {
                if (visible(unit, current.point, goal)) return route(current, goal);
                open.add(new Search(current, index, goal));
                continue;
            }
            if (region.boxes == null) {
                open.add(new Search(current, region.first, goal));
                open.add(new Search(current, region.second, goal));
                continue;
            }
            for (var point : corners.computeIfAbsent(region, key -> exposedCorners(unit, key.boxes))) {
                double cost = current.cost + distance(current.point, point);
                var known = best.get(point);
                if (known != null && known.cost <= cost) continue;
                if (!visible(unit, current.point, point)) continue;
                var step = new Step(point, current, cost, cost + distance(point, goal));
                best.put(point, step);
                open.add(new Search(step, null, step.estimate));
            }
        }
        return List.of();
    }

    private List<Target> exposedCorners(Entity unit, List<Obstacle> boxes) {
        var corners = new LinkedHashSet<Target>();
        for (var box : boxes) {
            if (box.entity == unit) continue;
            corners.add(new Target(box.left, box.top));
            corners.add(new Target(box.right, box.top));
            corners.add(new Target(box.left, box.bottom));
            corners.add(new Target(box.right, box.bottom));
        }
        corners.removeIf(point -> inside(unit, point));
        return List.copyOf(corners);
    }

    private static List<Target> route(Step current, Target goal) {
        var result = new ArrayList<Target>();
        result.add(goal);
        for (var step = current; step.previous != null; step = step.previous) result.add(step.point);
        return result.reversed();
    }

    private boolean inside(Entity unit, Target point) {
        return !WorldBounds.contains(point.x(), point.y()) || index.contains(unit, point);
    }

    private boolean visible(Entity unit, Target from, Target to) {
        if (!WorldBounds.contains(to.x(), to.y())) return false;
        if (index != null) return !index.blocks(unit, from, to);
        return allowedFraction(unit, from.x(), from.y(), to.x(), to.y()) == 1;
    }

    private static final class ObstacleTree {
        private final float left;

        private final float top;

        private final float right;

        private final float bottom;

        private final ObstacleTree first;

        private final ObstacleTree second;

        private final List<Obstacle> boxes;

        ObstacleTree(List<Obstacle> entries) {
            float minX = Float.POSITIVE_INFINITY;
            float minY = Float.POSITIVE_INFINITY;
            float maxX = Float.NEGATIVE_INFINITY;
            float maxY = Float.NEGATIVE_INFINITY;
            for (var box : entries) {
                minX = Math.min(minX, box.left);
                minY = Math.min(minY, box.top);
                maxX = Math.max(maxX, box.right);
                maxY = Math.max(maxY, box.bottom);
            }
            left = minX;
            top = minY;
            right = maxX;
            bottom = maxY;
            if (entries.size() <= 8) {
                boxes = List.copyOf(entries);
                first = second = null;
            } else {
                boxes = null;
                boolean horizontal = right - left >= bottom - top;
                entries.sort(Comparator.comparingDouble(box -> horizontal ? box.left + box.right : box.top + box.bottom));
                int middle = entries.size() / 2;
                first = new ObstacleTree(entries.subList(0, middle));
                second = new ObstacleTree(entries.subList(middle, entries.size()));
            }
        }

        double distanceTo(Target point) {
            float dx = Math.max(0, Math.max(left - point.x(), point.x() - right));
            float dy = Math.max(0, Math.max(top - point.y(), point.y() - bottom));
            return Math.hypot(dx, dy);
        }

        boolean contains(Entity unit, Target point) {
            if (point.x() <= left || point.x() >= right || point.y() <= top || point.y() >= bottom) return false;
            if (boxes == null) return first.contains(unit, point) || second.contains(unit, point);
            for (var box : boxes) {
                if (box.entity != unit && point.x() > box.left && point.x() < box.right
                        && point.y() > box.top && point.y() < box.bottom) return true;
            }
            return false;
        }

        boolean blocks(Entity unit, Target from, Target to) {
            if (Math.max(from.x(), to.x()) <= left || Math.min(from.x(), to.x()) >= right
                    || Math.max(from.y(), to.y()) <= top || Math.min(from.y(), to.y()) >= bottom) return false;
            if (boxes != null) return allowedFraction(unit, from.x(), from.y(), to.x(), to.y(), boxes, false) < 1;
            float dx = to.x() - from.x();
            float dy = to.y() - from.y();
            if (dx != 0 && dy != 0) {
                float enterX = ((dx > 0 ? left : right) - from.x()) / dx;
                float enterY = ((dy > 0 ? top : bottom) - from.y()) / dy;
                float exitX = ((dx > 0 ? right : left) - from.x()) / dx;
                float exitY = ((dy > 0 ? bottom : top) - from.y()) / dy;
                if (Math.max(enterX, enterY) >= Math.min(exitX, exitY)) return false;
            }
            return first.blocks(unit, from, to) || second.blocks(unit, from, to);
        }
    }

    private static double distance(Target from, Target to) {
        return Math.hypot(to.x() - from.x(), to.y() - from.y());
    }

    // Sweep the unit center against boxes expanded by its footprint. Parallel movement along a face is allowed.
    float allowedFraction(Entity unit, float x, float y, float endX, float endY) {
        return allowedFraction(unit, x, y, endX, endY, obstacles, false);
    }

    private static float allowedFraction(Entity unit, float x, float y, float endX, float endY,
                                  Iterable<Obstacle> boxes, boolean wandering) {
        float dx = endX - x;
        float dy = endY - y;
        float limit = 1;
        for (var box : boxes) {
            if (box.entity == unit || Math.max(x, endX) <= box.left || Math.min(x, endX) >= box.right
                    || Math.max(y, endY) <= box.top || Math.min(y, endY) >= box.bottom) continue;
            float enterX = dx == 0 ? Float.NEGATIVE_INFINITY : ((dx > 0 ? box.left : box.right) - x) / dx;
            float enterY = dy == 0 ? Float.NEGATIVE_INFINITY : ((dy > 0 ? box.top : box.bottom) - y) / dy;
            float entry = Math.max(enterX, enterY);
            if (entry < 0) {
                if (wandering) {
                    if (endX > box.left && endX < box.right && endY > box.top && endY < box.bottom) return 0;
                    if (dx * (box.left + box.right - 2 * x) + dy * (box.top + box.bottom - 2 * y) > 0) return 0;
                    continue;
                }
                // A wall placed against a unit may already overlap its footprint. Let it move away.
                float nearestX = Math.min(x - box.left, box.right - x);
                float nearestY = Math.min(y - box.top, box.bottom - y);
                if (Math.min(nearestX, nearestY) > UNIT_HALF_SIZE) continue;
                boolean deeperX = dx * (box.left + box.right - 2 * x) > 0;
                boolean deeperY = dy * (box.top + box.bottom - 2 * y) > 0;
                if ((nearestX < nearestY && deeperX) || (nearestY < nearestX && deeperY)
                        || (nearestX == nearestY && deeperX && deeperY)) return 0;
                continue;
            }
            if (entry >= limit) continue;
            float exitX = dx == 0 ? Float.POSITIVE_INFINITY : ((dx > 0 ? box.right : box.left) - x) / dx;
            float exitY = dy == 0 ? Float.POSITIVE_INFINITY : ((dy > 0 ? box.bottom : box.top) - y) / dy;
            if (entry < Math.min(exitX, exitY)) limit = entry;
        }
        return limit;
    }
}
