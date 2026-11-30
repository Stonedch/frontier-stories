package com.stonedch.frontierstories.ecs.component;

import com.badlogic.gdx.math.Vector2;

public final class Movement implements Component {
    private final Vector2 velocity = new Vector2();
    private Position target;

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
