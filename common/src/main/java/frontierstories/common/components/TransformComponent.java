package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.WorldBounds;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public record TransformComponent(float x, float y, Direction direction) implements Component {
    public TransformComponent {
        if (!Float.isFinite(x) || !Float.isFinite(y)) throw new IllegalArgumentException("editor.invalidNumber");
        Objects.requireNonNull(direction);
        x = WorldBounds.clamp(x);
        y = WorldBounds.clamp(y);
    }

    static Consumer<Entity> define(ComponentForm form, TransformComponent initial) {
        var start = initial == null ? new TransformComponent(0, 0, Direction.SOUTH) : initial;
        var x = form.number("x", start.x());
        var y = form.number("y", start.y());
        var direction = form.select("direction", start.direction(), List.of(Direction.values()), Direction::name);
        return entity -> {
            var current = initial == null ? start : entity.get(TransformComponent.class);
            var position = new TransformComponent(x.orCurrent(current.x()), y.orCurrent(current.y()),
                direction.orCurrent(current.direction()));
            entity.add(GridPlacementComponent.place(entity, position));
        };
    }

    public enum Direction { NORTH, EAST, SOUTH, WEST }
}
