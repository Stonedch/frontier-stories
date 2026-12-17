package frontierstories.common.simulation;

import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.event.EventBus;
import frontierstories.common.prototypes.PrototypeRegistry;

import java.util.Objects;

public record SimulationContext(EntityRegistry entityRegistry, EventBus events, GameClock clock,
                                PrototypeRegistry prototypes, TileMap tiles) {
    public SimulationContext {
        Objects.requireNonNull(entityRegistry, "entityRegistry");
        Objects.requireNonNull(events, "events");
        Objects.requireNonNull(clock, "clock");
        Objects.requireNonNull(prototypes, "prototypes");
        Objects.requireNonNull(tiles, "tiles");
    }
}
