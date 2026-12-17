package frontierstories.common.simulation;

import frontierstories.common.components.CollisionComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;

import java.util.ArrayList;
import java.util.List;

final class MovementCollision {
    private static final float UNIT_HALF_SIZE = TileMap.SIZE / 4f;

    private record Obstacle(Entity entity, float left, float top, float right, float bottom) { }

    private final List<Obstacle> obstacles = new ArrayList<>();

    void refresh(Iterable<Entity> entities) {
        obstacles.clear();
        for (var entity : entities) {
            var collision = entity.get(CollisionComponent.class);
            if (collision == null) continue;
            var position = entity.get(TransformComponent.class);
            if (position == null) continue;
            float w = collision.width() / 2 + UNIT_HALF_SIZE;
            float h = collision.height() / 2 + UNIT_HALF_SIZE;
            obstacles.add(new Obstacle(entity, position.x() - w, position.y() - h, position.x() + w, position.y() + h));
        }
    }

    // Sweep the unit center against boxes expanded by its footprint. Parallel movement along a face is allowed.
    float allowedFraction(Entity unit, float x, float y, float endX, float endY) {
        float dx = endX - x;
        float dy = endY - y;
        float limit = 1;
        for (var box : obstacles) {
            if (box.entity == unit || Math.max(x, endX) <= box.left || Math.min(x, endX) >= box.right
                    || Math.max(y, endY) <= box.top || Math.min(y, endY) >= box.bottom) continue;
            float enterX = dx == 0 ? Float.NEGATIVE_INFINITY : ((dx > 0 ? box.left : box.right) - x) / dx;
            float enterY = dy == 0 ? Float.NEGATIVE_INFINITY : ((dy > 0 ? box.top : box.bottom) - y) / dy;
            float entry = Math.max(enterX, enterY);
            if (entry < 0) {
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
