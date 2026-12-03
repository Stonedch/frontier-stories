package com.stonedch.frontierstories.features.movement.component;

import com.stonedch.frontierstories.ecs.Component;
import com.stonedch.frontierstories.features.movement.records.Position;

import java.util.Objects;

public final class Location implements Component {
    private Position position;

    public Location(Position position) {
        this.position = Objects.requireNonNull(position, "position");
    }

    public Position position() {
        return position;
    }

    public void moveTo(float x, float y) {
        position = new Position(x, y);
    }
}
