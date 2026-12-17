package frontierstories.client.presentation.systems.movement;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import frontierstories.client.input.SquadInput;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.PresentationSystem;
import frontierstories.client.ui.kit.UiTheme;
import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.MovementComponent.Target;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.MovementCollision;
import frontierstories.common.simulation.TileMap;

import java.util.Set;

public final class RouteRenderSystem extends PresentationSystem {
    private final ShapeRenderer lines = new ShapeRenderer();

    private final Set<Entity> selected;

    private final SquadInput orders;

    private final TileMap tiles;

    private final MovementCollision collision = new MovementCollision();

    private UiTheme theme;

    public RouteRenderSystem(PresentationContext context, Set<Entity> selected, SquadInput orders, TileMap tiles) {
        super(context);
        this.tiles = tiles;
        this.selected = selected;
        this.orders = orders;
    }

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        if (theme != context().stage().theme()) {
            theme = context().stage().theme();
            lines.setColor(Color.valueOf(context().stage().settings().color("muted")));
        }
        var viewport = context().viewport();
        if (viewport.getScreenWidth() <= 0) return;
        var preview = orders.preview();
        if (selected.isEmpty() && preview.isEmpty()) return;
        if (!preview.isEmpty()) collision.refresh(entities);
        var camera = (OrthographicCamera) viewport.getCamera();
        float pixel = viewport.getWorldWidth() * camera.zoom / viewport.getScreenWidth();
        lines.setProjectionMatrix(camera.combined);
        lines.begin(ShapeRenderer.ShapeType.Filled);
        for (var member : selected) {
            var position = member.get(TransformComponent.class);
            var motion = member.get(MovementComponent.class);
            if (position == null || motion == null) continue;
            float x = position.x();
            float y = position.y();
            var destination = preview.get(member);
            if (destination == null || orders.appendingRoute()) {
                for (var point : motion.route()) {
                    if (x != point.x() || y != point.y()) lines.rectLine(x, y, point.x(), point.y(), pixel);
                    lines.circle(point.x(), point.y(), 2 * pixel, 12);
                    x = point.x();
                    y = point.y();
                }
            }
            if (destination != null && (x != destination.x() || y != destination.y())) {
                for (var point : collision.path(tiles, member, new Target(x, y), destination)) {
                    lines.rectLine(x, y, point.x(), point.y(), pixel);
                    x = point.x();
                    y = point.y();
                }
            }
        }
        Target previous = null;
        for (var target : preview.values()) {
            if (previous != null) lines.rectLine(previous.x(), previous.y(), target.x(), target.y(), pixel);
            lines.circle(target.x(), target.y(), 3 * pixel, 12);
            previous = target;
        }
        lines.end();
    }

    @Override
    public void dispose() {
        lines.dispose();
    }
}
