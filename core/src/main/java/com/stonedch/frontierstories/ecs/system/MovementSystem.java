package com.stonedch.frontierstories.ecs.system;

import com.badlogic.gdx.math.Vector2;
import com.stonedch.frontierstories.ecs.World;
import com.stonedch.frontierstories.ecs.component.Movement;
import com.stonedch.frontierstories.ecs.component.Position;
import com.stonedch.frontierstories.ecs.component.Spacewalking;
import com.stonedch.frontierstories.ecs.component.UnitStats;

public final class MovementSystem implements System {
    private static final float STEERING_RATE = 5f;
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
            var stats = entity.get(UnitStats.class);
            var skill = entity.get(Spacewalking.class);
            float travelSpeed = (stats == null ? UnitStats.DEFAULT : stats).spaceSpeed(skill);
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
                        if (skill != null) {
                            skill.completeRoute();
                        }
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
                if (target != null && skill != null) {
                    skill.recordTravel(Math.hypot(dx, dy));
                }
            }
            if (x != position.x() || y != position.y()) {
                entity.add(new Position(x, y));
            }
        }
    }
}
