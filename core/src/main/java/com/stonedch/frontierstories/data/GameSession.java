package com.stonedch.frontierstories.data;

import com.stonedch.frontierstories.ecs.World;
import com.stonedch.frontierstories.ecs.system.MovementSystem;

public final class GameSession {
    private final SessionRules rules;
    private final World world;
    private final Squad squad;
    private final GameClock clock = new GameClock();

    public GameSession(SessionRules rules, World world) {
        this.rules = rules;
        this.world = world;
        squad = new Squad(world);
        world.addSystem(new MovementSystem());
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

    public GameClock clock() {
        return clock;
    }
}
