package frontierstories.common.simulation;

import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.MovementComponent.Target;
import frontierstories.common.components.OwnerComponent;
import frontierstories.common.components.SquadComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.components.TransformComponent.Direction;
import frontierstories.common.ecs.Entity;
import frontierstories.common.event.EventRegistry.Subscription;

import java.util.UUID;

public final class MovementSystem implements SimulationSystem {
    private static final float SPACE_ACCELERATION_SECONDS = 6f;

    public record Order(UUID playerId, Entity member, Target target, boolean append) { }

    private final Subscription orders;

    private final TileMap tiles;

    public MovementSystem(SimulationContext context) {
        tiles = context.tiles();
        orders = context.events().subscribe(Order.class, order -> {
            var member = order.member();
            var squad = member.get(SquadComponent.class);
            var owner = member.get(OwnerComponent.class);
            if (owner == null || !owner.playerId().equals(order.playerId())) return;
            var motion = member.get(MovementComponent.class);
            if (squad == null || !squad.playerId().equals(order.playerId()) || motion == null
                    || !context.entityRegistry().contains(member) || member.get(TransformComponent.class) == null) return;
            member.add(motion.withDestination(order.target(), order.append()));
        });
    }

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        if (!(delta > 0) || !Float.isFinite(delta)) return;
        int steps = (int) Math.ceil(delta * 60);
        for (var entity : entities) {
            var motion = entity.get(MovementComponent.class);
            if (motion == null || (motion.route().isEmpty() && motion.velocityX() == 0 && motion.velocityY() == 0)) continue;
            var transform = entity.get(TransformComponent.class);
            if (transform != null) move(entity, transform, motion, steps, delta / steps);
        }
    }

    private void move(Entity entity, TransformComponent transform, MovementComponent motion, int steps, float dt) {
        float x = transform.x();
        float y = transform.y();
        float vx = motion.velocityX();
        float vy = motion.velocityY();
        float acceleration = motion.spaceSpeed() / SPACE_ACCELERATION_SECONDS;
        var route = motion.route();
        int next = 0;
        var direction = transform.direction();
        for (int i = 0; i < steps; i++) {
            boolean grounded = tiles.get(TileMap.Cell.at(x, y)) != null;
            if (next == route.size()) {
                if (grounded) {
                    vx = vy = 0;
                    break;
                }
                float speed = (float) Math.hypot(vx, vy);
                if (speed == 0) break;
                float time = Math.min(dt, speed / acceleration);
                float remaining = Math.max(0, speed - acceleration * dt) / speed;
                x += vx * (1 + remaining) * 0.5f * time;
                y += vy * (1 + remaining) * 0.5f * time;
                vx *= remaining;
                vy *= remaining;
                continue;
            }
            var target = route.get(next);
            float dx = target.x() - x;
            float dy = target.y() - y;
            float distance = (float) Math.hypot(dx, dy);
            if (grounded) {
                float scale = distance == 0 ? 0 : motion.groundSpeed() / distance;
                vx = dx * scale;
                vy = dy * scale;
                if (distance <= motion.groundSpeed() * dt) {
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
                // Limit thrust, including when a new order reverses the current course.
                float scale = motion.spaceSpeed() / distance;
                float changeX = dx * scale - vx;
                float changeY = dy * scale - vy;
                float change = (float) Math.hypot(changeX, changeY);
                float factor = change > acceleration * dt ? acceleration * dt / change : 1f;
                float nextX = vx + changeX * factor;
                float nextY = vy + changeY * factor;
                float stepX = (vx + nextX) * 0.5f * dt;
                float stepY = (vy + nextY) * 0.5f * dt;
                if (passesTarget(dx, dy, stepX, stepY)) next++;
                x += stepX;
                y += stepY;
                vx = nextX;
                vy = nextY;
            }
            if (Math.abs(vx) > Math.abs(vy)) direction = vx > 0 ? Direction.EAST : Direction.WEST;
            else if (vy != 0) direction = vy > 0 ? Direction.SOUTH : Direction.NORTH;
        }
        if (next == route.size() && tiles.get(TileMap.Cell.at(x, y)) != null) vx = vy = 0;
        entity.add(new TransformComponent(x, y, direction));
        entity.add(new MovementComponent(motion.groundSpeed(), motion.spaceSpeed(), vx, vy,
            next == 0 ? route : route.subList(next, route.size())));
    }

    private static boolean passesTarget(float dx, float dy, float stepX, float stepY) {
        // Check the whole step so a fast unit cannot skip the two-unit waypoint radius.
        float lengthSquared = stepX * stepX + stepY * stepY;
        float projection = dx * stepX + dy * stepY;
        if (projection < 0 || projection > lengthSquared || lengthSquared == 0) return false;
        float cross = dx * stepY - dy * stepX;
        return cross * cross <= 4 * lengthSquared;
    }

    @Override
    public void dispose() {
        orders.close();
    }
}
