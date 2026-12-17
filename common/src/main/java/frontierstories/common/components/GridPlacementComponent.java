package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.TileMap;

import java.util.function.Consumer;

public record GridPlacementComponent() implements Component {
    public static TransformComponent place(Entity entity, TransformComponent position) {
        if (entity.get(GridPlacementComponent.class) == null) return position;
        var cell = TileMap.Cell.at(position.x(), position.y());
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
