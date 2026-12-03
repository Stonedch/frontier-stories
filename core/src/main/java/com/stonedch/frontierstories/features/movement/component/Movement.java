package com.stonedch.frontierstories.features.movement.component;

import com.badlogic.gdx.math.Vector2;
import com.stonedch.frontierstories.ecs.Component;
import com.stonedch.frontierstories.features.movement.records.Position;
import com.stonedch.frontierstories.features.movement.Travel;

public final class Movement implements Component {
    private final Vector2 velocity = new Vector2();
    private final Travel travel;
    private Position target;

    public Movement(Travel travel) {
        this.travel = java.util.Objects.requireNonNull(travel);
    }

    public Travel travel() {
        return travel;
    }

    public Vector2 velocity() {
        return velocity;
    }

    public Position target() {
        return target;
    }

    public void setTarget(Position target) {
        this.target = target;
    }

    public void arrive() {
        target = null;
    }
}
