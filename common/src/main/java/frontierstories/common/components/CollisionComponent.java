package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.TileMap;

import java.util.function.Consumer;

public record CollisionComponent(float width, float height) implements Component {
    public CollisionComponent {
        if (!(width > 0 && height > 0) || !Float.isFinite(width) || !Float.isFinite(height)) {
            throw new IllegalArgumentException("editor.invalidCollision");
        }
    }

    static Consumer<Entity> define(ComponentForm form, CollisionComponent initial) {
        var start = initial == null ? new CollisionComponent(TileMap.SIZE, TileMap.SIZE) : initial;
        var width = form.number("width", start.width());
        var height = form.number("height", start.height());
        return entity -> entity.add(new CollisionComponent(width.value(), height.value()));
    }
}
