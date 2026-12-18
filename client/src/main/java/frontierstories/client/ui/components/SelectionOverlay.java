package frontierstories.client.ui.components;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import frontierstories.client.input.SquadInput;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.common.components.MineableComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.simulation.TileMap;

public final class SelectionOverlay extends Actor {
    private final PresentationContext context;

    private final Drawable mining;

    private final Drawable cancelOrders;

    private final SquadInput input;

    private final Drawable accent;

    private final Vector2 first = new Vector2();

    private final Vector2 last = new Vector2();

    public SelectionOverlay(PresentationContext context, SquadInput input) {
        this.context = context;
        this.input = input;
        var stage = context.stage();
        accent = stage.theme().swatch(stage.settings().color("accent"));
        mining = stage.theme().swatch("#FFCA55");
        cancelOrders = stage.theme().swatch(stage.settings().color("danger"));
        setTouchable(Touchable.disabled);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float color = batch.getPackedColor();
        for (var entity : context.entityRegistry().entities()) {
            var wall = entity.get(MineableComponent.class);
            if (wall == null || wall.orderedBy() == null) continue;
            var position = entity.get(TransformComponent.class);
            if (position == null) continue;
            var cell = TileMap.Cell.at(position.x(), position.y());
            float half = TileMap.SIZE / 2f - 2;
            project(first.set(cell.centerX() - half, cell.centerY() - half));
            project(last.set(cell.centerX() + half, cell.centerY() + half));
            box(batch, mining, parentAlpha);
        }
        if (input.miningBox(first, last)) {
            project(first);
            project(last);
            box(batch, input.areaOrder() == SquadInput.AreaOrder.CANCEL ? cancelOrders : mining, parentAlpha);
        } else if (input.selectionBox(first, last)) box(batch, accent, parentAlpha);
        batch.setPackedColor(color);
    }

    private void project(Vector2 point) {
        context.viewport().project(point);
        point.y = Gdx.graphics.getHeight() - point.y;
        context.stage().screenToStageCoordinates(point);
    }

    private void box(Batch batch, Drawable paint, float alpha) {
        float x = Math.round(Math.min(first.x, last.x));
        float y = Math.round(Math.min(first.y, last.y));
        float width = Math.max(1, Math.round(Math.abs(first.x - last.x)));
        float height = Math.max(1, Math.round(Math.abs(first.y - last.y)));
        if (x + width < 0 || y + height < 0 || x > getStage().getWidth() || y > getStage().getHeight()) return;
        batch.setColor(1, 1, 1, alpha * 0.16f);
        paint.draw(batch, x, y, width, height);
        batch.setColor(1, 1, 1, alpha);
        paint.draw(batch, x, y, width, 1);
        paint.draw(batch, x, y + height - 1, width, 1);
        paint.draw(batch, x, y, 1, height);
        paint.draw(batch, x + width - 1, y, 1, height);
    }
}
