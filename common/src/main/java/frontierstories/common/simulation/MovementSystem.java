package frontierstories.common.simulation;

import frontierstories.common.components.BedComponent;
import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.MovementComponent.Target;
import frontierstories.common.components.OwnerComponent;
import frontierstories.common.components.SquadComponent;
import frontierstories.common.components.StatsComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.components.TransformComponent.Direction;
import frontierstories.common.components.WanderingComponent;
import frontierstories.common.components.WorkComponent;
import frontierstories.common.config.MovementSettings;
import frontierstories.common.config.StatDefinition;
import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;
import frontierstories.common.event.EventRegistry.Subscription;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class MovementSystem implements SimulationSystem {
    public record Order(UUID playerId, Entity member, Target target, boolean append, Entity bed) {
        public Order(UUID playerId, Entity member, Target target, boolean append) {
            this(playerId, member, target, append, null);
        }
    }

    public record Rest(Entity bed, Target target, boolean automatic) implements Component {
        public boolean lying(Entity member) {
            var motion = member.get(MovementComponent.class);
            var position = member.get(TransformComponent.class);
            return motion != null && motion.route().isEmpty() && position != null
                && position.x() == target.x() && position.y() == target.y();
        }
    }

    private final SimulationContext context;

    private boolean validBed(Entity bed, Target target) {
        var position = bed.get(TransformComponent.class);
        return context.entityRegistry().contains(bed) && bed.get(BedComponent.class) != null
            && position != null && position.x() == target.x() && position.y() == target.y();
    }

    // Keep autonomous destinations separate from saved and queued player orders.
    private record WanderState(Target target, float pause) implements Component { }

    private static final int WANDER_RADIUS = 3;

    private final Subscription orders;

    private final TileMap tiles;

    private final MovementCollision collision = new MovementCollision();

    static boolean canOrder(SimulationContext context, Entity member, UUID playerId) {
        var squad = member.get(SquadComponent.class);
        var owner = member.get(OwnerComponent.class);
        return owner != null && owner.playerId().equals(playerId) && squad != null && squad.playerId().equals(playerId)
            && context.entityRegistry().contains(member) && member.get(TransformComponent.class) != null
            && member.get(MovementComponent.class) != null;
    }

    public MovementSystem(SimulationContext context) {
        this.context = context;
        tiles = context.tiles();
        orders = context.events().subscribe(Order.class, order -> {
            var member = order.member();
            if (!canOrder(context, member, order.playerId())) return;
            if (order.bed() != null) {
                if (!validBed(order.bed(), order.target())) return;
                for (var unit : context.entityRegistry().entities()) {
                    var rest = unit.get(Rest.class);
                    if (rest != null && rest.bed() == order.bed()) return;
                }
            }
            var motion = member.get(MovementComponent.class);
            var position = member.get(TransformComponent.class);
            var start = order.append() && !motion.route().isEmpty()
                ? motion.route().getLast() : new Target(position.x(), position.y());
            collision.refresh(context.entityRegistry().entities());
            var path = collision.path(tiles, member, start, order.target());
            if (!path.isEmpty()) {
                member.remove(MiningSystem.Task.class);
                if (order.bed() == null) member.remove(Rest.class);
                else member.add(new Rest(order.bed(), order.target(), false));
                member.add(motion.withPath(path, order.append()));
            }
        });
    }

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        if (!(delta > 0) || !Float.isFinite(delta)) return;
        int steps = (int) Math.ceil(delta * 60);
        collision.refresh(entities, true);
        for (var entity : entities) {
            var motion = entity.get(MovementComponent.class);
            if (motion == null) continue;
            var transform = entity.get(TransformComponent.class);
            if (transform == null) continue;
            var rest = entity.get(Rest.class);
            if (rest != null) {
                if (!validBed(rest.bed(), rest.target())) {
                    entity.remove(Rest.class);
                    if (rest.automatic()) {
                        entity.add(new MovementComponent(motion.groundSpeed(), motion.spaceSpeed()));
                        continue;
                    }
                } else if (rest.lying(entity)) continue;
                else if (motion.route().isEmpty()) entity.remove(Rest.class);
            }
            var state = entity.get(WanderState.class);
            var wander = wanderTarget(entity, transform, motion, state, delta);
            if (wander == null && motion.route().isEmpty()) {
                if (state != null && state.target() != null) {
                    entity.add(new MovementComponent(motion.groundSpeed(), motion.spaceSpeed()));
                    continue;
                }
                if (motion.velocityX() == 0 && motion.velocityY() == 0) continue;
            }
            move(entity, transform, motion, wander, steps, delta / steps);
        }
    }

    private Target wanderTarget(Entity unit, TransformComponent position, MovementComponent motion,
                                WanderState state, float delta) {
        if (!motion.route().isEmpty() || unit.get(MiningSystem.Task.class) != null
                || unit.get(WanderingComponent.class) == null || !WorkComponent.isEnabled(unit)) {
            if (state != null) unit.remove(WanderState.class);
            return null;
        }
        var origin = TileMap.Cell.at(position.x(), position.y());
        if (tiles.get(origin) == null) {
            if (state != null) unit.remove(WanderState.class);
            return null;
        }
        if (state != null && state.pause() > delta) {
            unit.add(new WanderState(null, state.pause() - delta));
            return null;
        }
        var start = new Target(position.x(), position.y());
        if (state != null && state.target() != null && collision.canWander(tiles, unit, start, state.target())) {
            return state.target();
        }
        var random = ThreadLocalRandom.current();
        Target choice = null;
        int count = 0;
        for (int dx = -WANDER_RADIUS; dx <= WANDER_RADIUS; dx++) {
            for (int dy = -WANDER_RADIUS; dy <= WANDER_RADIUS; dy++) {
                if ((dx == 0 && dy == 0) || dx * dx + dy * dy > WANDER_RADIUS * WANDER_RADIUS) continue;
                var cell = origin.offset(dx, dy);
                if (tiles.get(cell) == null) continue;
                var goal = new Target(cell.centerX(), cell.centerY());
                if (!collision.canWander(tiles, unit, start, goal)) continue;
                count++;
                if (random.nextInt(count) == 0) choice = goal;
            }
        }
        unit.add(choice == null ? wanderPause() : new WanderState(choice, 0));
        return choice;
    }

    private static WanderState wanderPause() {
        return new WanderState(null, ThreadLocalRandom.current().nextFloat(1, 3));
    }

    private void move(Entity entity, TransformComponent transform, MovementComponent motion, Target wander, int steps, float dt) {
        float x = transform.x();
        float y = transform.y();
        float vx = motion.velocityX();
        float vy = motion.velocityY();
        double brakingSecondsLeft = motion.brakingSecondsLeft();
        var initialStats = StatsComponent.of(entity);
        float statMultiplier = StatsComponent.statMultiplier(entity);
        var stats = initialStats;
        var route = wander == null ? motion.route() : List.of(wander);
        boolean stopAtEnd = entity.get(MiningSystem.Task.class) != null || entity.get(Rest.class) != null;
        int next = 0;
        var direction = transform.direction();
        for (int i = 0; i < steps; i++) {
            float startX = x;
            float startY = y;
            float groundSpeed = stats.groundSpeed(motion, statMultiplier);
            float spaceSpeed = stats.spaceSpeed(motion, statMultiplier);
            // Keep the time to reach full speed independent of speed bonuses.
            float acceleration = MovementSettings.SPACE_ACCELERATION * (spaceSpeed / MovementSettings.SPACE.baseSpeed());
            boolean grounded = tiles.get(TileMap.Cell.at(x, y)) != null;
            var target = next == route.size() ? null : route.get(next);
            float dx = target == null ? 0 : target.x() - x;
            float dy = target == null ? 0 : target.y() - y;
            float distance = (float) Math.hypot(dx, dy);
            if (target == null) {
                if (grounded) {
                    vx = vy = 0;
                    break;
                }
                if (vx == 0 && vy == 0) break;
                // Reduce the actual arrival velocity linearly over a fixed duration.
                if (brakingSecondsLeft == 0) brakingSecondsLeft = MovementSettings.SPACE_BRAKING_SECONDS;
                float time = (float) Math.min(dt, brakingSecondsLeft);
                double before = brakingSecondsLeft;
                brakingSecondsLeft = Math.max(0, before - dt);
                float remaining = (float) (brakingSecondsLeft / before);
                x += vx * (1 + remaining) * 0.5f * time;
                y += vy * (1 + remaining) * 0.5f * time;
                vx *= remaining;
                vy *= remaining;
            } else if (grounded) {
                brakingSecondsLeft = 0;
                float scale = distance == 0 ? 0 : groundSpeed / distance;
                vx = dx * scale;
                vy = dy * scale;
                if (distance <= groundSpeed * dt) {
                    x = target.x();
                    y = target.y();
                    next++;
                } else {
                    x += vx * dt;
                    y += vy * dt;
                }
            } else if (distance == 0) {
                next++;
            } else {
                // Brake at corners and at the mining position instead of drifting past it.
                boolean stopAtTarget = stopAtEnd || next + 1 < route.size();
                if (stopAtTarget) spaceSpeed = Math.min(spaceSpeed, (float) Math.sqrt(acceleration * distance));
                float currentX = vx;
                float currentY = vy;
                if (brakingSecondsLeft > 0) {
                    // Retain forward momentum and shed sideways or reverse motion on a fixed timer.
                    float forward = Math.max(0, Math.min(spaceSpeed, (vx * dx + vy * dy) / distance));
                    float fraction = (float) Math.min(1, dt / brakingSecondsLeft);
                    brakingSecondsLeft = Math.max(0, brakingSecondsLeft - dt);
                    currentX += (dx / distance * forward - vx) * fraction;
                    currentY += (dy / distance * forward - vy) * fraction;
                }
                float scale = spaceSpeed / distance;
                float changeX = dx * scale - currentX;
                float changeY = dy * scale - currentY;
                float change = (float) Math.hypot(changeX, changeY);
                float factor = change > acceleration * dt ? acceleration * dt / change : 1f;
                float nextX = currentX + changeX * factor;
                float nextY = currentY + changeY * factor;
                float stepX = (vx + nextX) * 0.5f * dt;
                float stepY = (vy + nextY) * 0.5f * dt;
                if (stopAtTarget && distance <= acceleration * dt * dt && Math.hypot(vx, vy) <= 2 * acceleration * dt) {
                    x = target.x();
                    y = target.y();
                    vx = vy = 0;
                    next++;
                } else {
                    if (!stopAtTarget && passesTarget(dx, dy, stepX, stepY)) next++;
                    x += stepX;
                    y += stepY;
                    vx = nextX;
                    vy = nextY;
                }
            }
            if (target != null && next == route.size()) {
                brakingSecondsLeft = 0;
                if (stopAtEnd) vx = vy = 0;
            }
            if (Math.abs(x) > WorldBounds.LIMIT) {
                x = WorldBounds.clamp(x);
                vx = 0;
            }
            if (Math.abs(y) > WorldBounds.LIMIT) {
                y = WorldBounds.clamp(y);
                vy = 0;
            }
            float fraction = collision.allowedFraction(entity, startX, startY, x, y);
            if (fraction < 1) {
                x = startX + (x - startX) * fraction;
                y = startY + (y - startY) * fraction;
                stats = travel(stats, startX, startY, x, y);
                next = route.size();
                vx = vy = 0;
                break;
            }
            stats = travel(stats, startX, startY, x, y);
            if (Math.abs(vx) > Math.abs(vy)) direction = vx > 0 ? Direction.EAST : Direction.WEST;
            else if (vy != 0) direction = vy > 0 ? Direction.SOUTH : Direction.NORTH;
        }
        if (next == route.size() && tiles.get(TileMap.Cell.at(x, y)) != null) vx = vy = 0;
        if (stats != initialStats) entity.add(stats);
        var position = new TransformComponent(x, y, direction);
        entity.add(position);
        collision.updateWanderObstacle(entity, position);
        if (wander != null && next == route.size()) entity.add(wanderPause());
        var remaining = next == 0 || wander != null ? motion.route() : route.subList(next, route.size());
        entity.add(new MovementComponent(motion.groundSpeed(), motion.spaceSpeed(), vx, vy, remaining, brakingSecondsLeft));
    }

    private StatsComponent travel(StatsComponent stats, float x, float y, float endX, float endY) {
        if (x == endX && y == endY) return stats;
        double distance = Math.hypot((double) endX - x, (double) endY - y) / TileMap.SIZE;
        double ground = distance * tiles.groundFraction(x, y, endX, endY);
        return stats.earn(ground * StatDefinition.GROUND.xpPerUnit(), (distance - ground) * StatDefinition.SPACE.xpPerUnit());
    }

    private static boolean passesTarget(float dx, float dy, float stepX, float stepY) {
        // Check the whole step so a fast unit cannot skip the two-unit waypoint radius.
        double lengthSquared = (double) stepX * stepX + (double) stepY * stepY;
        double projection = (double) dx * stepX + (double) dy * stepY;
        if (projection < 0 || projection > lengthSquared || lengthSquared == 0) return false;
        double cross = (double) dx * stepY - (double) dy * stepX;
        return cross * cross <= 4 * lengthSquared;
    }

    @Override
    public void dispose() {
        orders.close();
    }
}
