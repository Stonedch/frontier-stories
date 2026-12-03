package com.stonedch.frontierstories.features.movement;

import com.stonedch.frontierstories.ecs.Entity;
import com.stonedch.frontierstories.features.movement.component.Location;
import com.stonedch.frontierstories.features.movement.component.Movement;
import com.stonedch.frontierstories.features.movement.record.Position;

public final class MovementHandler {
    private final Location location;
    private final Movement movement;

    private MovementHandler(Position position, Travel travel) {
        location = new Location(position);
        movement = new Movement(travel);
    }

    public static MovementHandler attach(Entity entity, Position position, Travel travel) {
        var body = new MovementHandler(position, travel);
        entity.add(body.location).add(body.movement);
        return body;
    }

    public Position position() {
        return location.position();
    }

    public Position target() {
        return movement.target();
    }

    public boolean orderMove(Position target) {
        if (target == null) {
            return false;
        }
        movement.setTarget(target);
        return true;
    }
}
