package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.TileMap;
import frontierstories.common.simulation.WorldBounds;

import java.util.function.Consumer;

public record GridPlacementComponent() implements Component {
    public static TransformComponent place(Entity entity, TransformComponent position) {
        if (entity.get(GridPlacementComponent.class) == null) return position;
        var cell = TileMap.Cell.at(position.x(), position.y());
        if (!WorldBounds.contains(cell)) {
            int limit = WorldBounds.CELL_LIMIT;
            cell = new TileMap.Cell(Math.clamp(cell.x(), -limit, limit - 1), Math.clamp(cell.y(), -limit, limit - 1));
        }
        return new TransformComponent(cell.centerX(), cell.centerY(), position.direction());
    }

    static Consumer<Entity> define(ComponentForm form, GridPlacementComponent initial) {
        return entity -> {
            entity.add(new GridPlacementComponent());
            var position = entity.get(TransformComponent.class);
            if (position != null) entity.add(place(entity, position));
        };
    }
}
