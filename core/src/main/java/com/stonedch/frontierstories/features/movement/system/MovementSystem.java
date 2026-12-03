package com.stonedch.frontierstories.features.movement.system;

import com.badlogic.gdx.math.Vector2;
import com.stonedch.frontierstories.ecs.Entity;
import com.stonedch.frontierstories.ecs.System;
import com.stonedch.frontierstories.features.movement.component.Location;
import com.stonedch.frontierstories.features.movement.component.Movement;

public final class MovementSystem implements System {
    private static final float STEERING_RATE = 5f;
    private static final float ARRIVAL_DISTANCE = 2f;
    private static final float MAX_STEP = 1f / 60f;
    private final Vector2 desiredVelocity = new Vector2();

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        if (!(delta > 0f) || !Float.isFinite(delta)) {
            return;
        }
        int steps = (int) Math.ceil(delta / MAX_STEP);
        float step = delta / steps;
        for (var entity : entities) {
            var movement = entity.get(Movement.class);
            var location = entity.get(Location.class);
            if (movement == null || location == null) {
                continue;
            }
            var position = location.position();
            var travel = movement.travel();
            float travelSpeed = travel.speed();
            float acceleration = travelSpeed * STEERING_RATE;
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
                        travel.completeRoute();
                        target = null;
                    } else {
                        float speed = Math.min(travelSpeed, (float) Math.sqrt(2f * acceleration * distance));
                        desiredVelocity.setLength(speed).sub(velocity).limit(acceleration * step);
                        velocity.add(desiredVelocity);
                    }
                }
                if (target == null && velocity.isZero()) {
                    break;
                }
                float dx = (oldX + velocity.x) * 0.5f * step;
                float dy = (oldY + velocity.y) * 0.5f * step;
                x += dx;
                y += dy;
                if (target != null) {
                    travel.recordDistance(Math.hypot(dx, dy));
                }
            }
            if (x != position.x() || y != position.y()) {
                location.moveTo(x, y);
            }
        }
    }
}
