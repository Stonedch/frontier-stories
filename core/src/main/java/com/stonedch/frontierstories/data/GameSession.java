package com.stonedch.frontierstories.data;

import com.stonedch.frontierstories.ecs.World;

public final class GameSession {
    private final SessionRules rules;
    private final World world;
    private final Squad squad;

    public GameSession(SessionRules rules, World world) {
        this.rules = rules;
        this.world = world;
        squad = new Squad(world);
    }

    public SessionRules rules() {
        return rules;
    }

    public World world() {
        return world;
    }

    public Squad squad() {
        return squad;
    }
}
