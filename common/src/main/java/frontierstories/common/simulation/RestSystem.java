package frontierstories.common.simulation;

import frontierstories.common.components.BedComponent;
import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.MovementComponent.Target;
import frontierstories.common.components.NeedsComponent;
import frontierstories.common.components.PrioritiesComponent;
import frontierstories.common.components.PrioritiesComponent.Priority;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.components.WorkComponent;
import frontierstories.common.config.NeedsSettings;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.MovementSystem.Rest;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

public final class RestSystem implements SimulationSystem {
    private final TileMap tiles;

    private final MovementCollision collision = new MovementCollision();

    private float assignmentDelay;

    public RestSystem(TileMap tiles) {
        this.tiles = tiles;
    }

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        if (!(delta > 0) || !Float.isFinite(delta)) return;
        var fatigue = NeedsSettings.NEEDS.get("fatigue");
        if (fatigue == null || fatigue.thresholds().size() < 2) return;
        double threshold = fatigue.thresholds().get(1).value();
        assignmentDelay -= delta;
        boolean assign = assignmentDelay <= 0;
        if (assign) assignmentDelay = 0.5f;
        var workers = new ArrayList<Entity>();
        for (var unit : entities) {
            var motion = unit.get(MovementComponent.class);
            if (motion == null) continue;
            var rest = unit.get(Rest.class);
            if (rest == null && !assign || rest != null && !rest.automatic()) continue;
            var needs = unit.get(NeedsComponent.class);
            var priorities = PrioritiesComponent.of(unit);
            boolean enabled = WorkComponent.isEnabled(unit) && priorities.rest() != Priority.OFF;
            double value = needs == null ? 0 : needs.values().get("fatigue");
            if (rest != null) {
                if (!enabled || value <= 0) {
                    unit.remove(Rest.class);
                    unit.add(new MovementComponent(motion.groundSpeed(), motion.spaceSpeed()));
                }
                continue;
            }
            if (!enabled || value < threshold || unit.get(TransformComponent.class) == null) continue;
            var task = unit.get(WorkSystem.Task.class);
            if (task == null && !motion.route().isEmpty()) continue;
            if (task != null && (!task.automatic() || priorities.rest().compareTo(task.priority(priorities)) < 0)) continue;
            workers.add(unit);
        }
        if (workers.isEmpty()) return;
        var occupied = new HashSet<Entity>();
        var beds = new ArrayList<Entity>();
        for (var entity : entities) {
            var rest = entity.get(Rest.class);
            if (rest != null) occupied.add(rest.bed());
            if (entity.get(BedComponent.class) != null && entity.get(TransformComponent.class) != null) beds.add(entity);
        }
        beds.removeAll(occupied);
        if (beds.isEmpty()) return;
        collision.refresh(entities);
        for (var unit : workers) {
            var position = unit.get(TransformComponent.class);
            var start = new Target(position.x(), position.y());
            beds.sort(Comparator.comparingDouble(bed -> {
                var target = bed.get(TransformComponent.class);
                return Math.hypot(target.x() - start.x(), target.y() - start.y());
            }));
            Entity selected = null;
            List<Target> route = List.of();
            for (var bed : beds) {
                var point = bed.get(TransformComponent.class);
                var target = new Target(point.x(), point.y());
                var path = collision.path(tiles, unit, start, target);
                if (path.isEmpty()) continue;
                boolean local = staysOnGrid(start, path);
                if (selected == null || local) {
                    selected = bed;
                    route = path;
                }
                if (local) break;
            }
            if (selected == null) continue;
            unit.remove(WorkSystem.Task.class);
            unit.add(new Rest(selected, route.getLast(), true));
            unit.add(unit.get(MovementComponent.class).withPath(route, false));
            beds.remove(selected);
            if (beds.isEmpty()) break;
        }
    }

    private boolean staysOnGrid(Target from, List<Target> path) {
        for (var to : path) {
            if (!tiles.covers(from.x(), from.y(), to.x(), to.y())) return false;
            from = to;
        }
        return true;
    }
}
