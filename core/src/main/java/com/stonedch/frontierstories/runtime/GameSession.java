package com.stonedch.frontierstories.runtime;

import com.stonedch.frontierstories.ecs.World;
import com.stonedch.frontierstories.features.squad.Squad;
import com.stonedch.frontierstories.features.time.GameClock;

public final class GameSession implements AutoCloseable {
    private final SessionRules rules;
    private final World world;
    private final Squad squad;
    private final GameClock clock;

    public GameSession(SessionRules rules, World world, Squad squad, GameClock clock) {
        this.rules = rules;
        this.world = world;
        this.squad = squad;
        this.clock = clock;
    }

    public SessionRules rules() {
        return rules;
    }

    @Override
    public void close() {
        squad.clear();
        world.clear();
    }

    public void update(float delta, boolean menuOpen) {
        float simulationDelta = menuOpen ? 0f : clock.advance(delta);
        if (simulationDelta > 0f) {
            world.update(simulationDelta);
        }
    }

    public Squad squad() {
        return squad;
    }

    public GameClock clock() {
        return clock;
    }
}
