package com.stonedch.frontierstories.ecs.system;

import com.badlogic.gdx.math.Vector2;
import com.stonedch.frontierstories.ecs.World;
import com.stonedch.frontierstories.ecs.component.Position;
import com.stonedch.frontierstories.ecs.component.Movement;

public final class MovementSystem implements System {
    private static final float TRAVEL_SPEED = 96f;
    private static final float ACCELERATION = TRAVEL_SPEED * 5f;
    private static final float ARRIVAL_DISTANCE = 2f;
    private static final float MAX_STEP = 1f / 60f;
    private final Vector2 desiredVelocity = new Vector2();

    @Override
    public void update(World world, float delta) {
        if (!(delta > 0f) || !Float.isFinite(delta)) {
            return;
        }
        int steps = (int) Math.ceil(delta / MAX_STEP);
        float step = delta / steps;
        for (var entity : world.query(Position.class, Movement.class)) {
            var movement = entity.get(Movement.class);
            var position = entity.get(Position.class);
            float x = position.x();
            float y = position.y();
            var velocity = movement.velocity();
            var target = movement.target();
            for (int i = 0; i < steps; i++) {
                float oldX = velocity.x;
                float oldY = velocity.y;
                if (target != null) {
                    desiredVelocity.set(target.x() - x, target.y() - y);
                    float distance = desiredVelocity.len();
                    if (distance <= ARRIVAL_DISTANCE) {
                        movement.arrive();
                        target = null;
                    } else {
                        float speed = Math.min(TRAVEL_SPEED, (float) Math.sqrt(2f * ACCELERATION * distance));
                        desiredVelocity.setLength(speed).sub(velocity).limit(ACCELERATION * step);
                        velocity.add(desiredVelocity);
                    }
                }
                if (target == null && velocity.isZero()) {
                    break;
                }
                x += (oldX + velocity.x) * 0.5f * step;
                y += (oldY + velocity.y) * 0.5f * step;
            }
            if (x != position.x() || y != position.y()) {
                entity.add(new Position(x, y));
            }
        }
    }
}
