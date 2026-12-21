package frontierstories.client.ui.components;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import frontierstories.client.input.DeveloperInput;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.systems.sprites.BodySpriteSystem;
import frontierstories.client.presentation.systems.sprites.SpriteRegistry;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;

import java.util.function.Supplier;

import static frontierstories.common.simulation.TileMap.SIZE;

public final class DeveloperOverlay extends Actor {
    private final PresentationContext context;

    private final SpriteRegistry sprites;

    private final Supplier<DeveloperInput> developer;

    private final Drawable danger;

    private final Drawable accent;

    private final Vector2 origin = new Vector2();

    private final Vector2 end = new Vector2();

    public DeveloperOverlay(PresentationContext context, SpriteRegistry sprites, Supplier<DeveloperInput> developer) {
        this.context = context;
        this.sprites = sprites;
        this.developer = developer;
        danger = context.stage().theme().swatch(context.stage().settings().color("danger"));
        accent = context.stage().theme().swatch(context.stage().settings().color("accent"));
        setTouchable(Touchable.disabled);
    }

    private void project(Vector2 point, float x, float y) {
        context.viewport().project(point.set(x, y));
        point.y = Gdx.graphics.getHeight() - point.y;
        context.stage().screenToStageCoordinates(point);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        var tools = developer.get();
        if (tools == null || !tools.active()) return;
        if (tools.selecting()) {
            var area = tools.area();
            if (area == null) return;
            float color = batch.getPackedColor();
            project(origin, area.first().x() * SIZE, (area.last().y() + 1) * SIZE);
            project(end, (area.last().x() + 1) * SIZE, area.first().y() * SIZE);
            highlight(batch, parentAlpha, accent);
            batch.setPackedColor(color);
            return;
        }
        int mx = Gdx.input.getX();
        int my = Gdx.input.getY();
        if (mx < 0 || my < 0 || mx >= Gdx.graphics.getWidth() || my >= Gdx.graphics.getHeight()) return;
        float color = batch.getPackedColor();
        if (tools.template() != null) {
            var anchor = tools.hoveredCell(mx, my);
            if (anchor == null) return;
            var preview = tools.template();
            batch.setColor(1, 1, 1, parentAlpha * 0.7f);
            for (var tile : preview.tiles.tiles()) {
                var cell = anchor.offset(tile.cell().x(), tile.cell().y());
                bounds(cell.centerX(), cell.centerY(), SIZE, SIZE);
                batch.draw(tools.preview(tile.id(), cell), origin.x, origin.y, end.x - origin.x, end.y - origin.y);
            }
            for (var entity : preview.entities.entities()) {
                drawEntity(batch, entity, false, parentAlpha, anchor.x() * SIZE, anchor.y() * SIZE);
            }
        } else if (tools.tiling()) {
            var cell = tools.hoveredCell(mx, my);
            if (cell == null) return;
            bounds(cell.centerX(), cell.centerY(), SIZE, SIZE);
            if (tools.erasing()) {
                highlight(batch, parentAlpha, danger);
            } else {
                batch.setColor(1, 1, 1, parentAlpha * 0.7f);
                batch.draw(tools.preview(tools.tile(), cell), origin.x, origin.y, end.x - origin.x, end.y - origin.y);
            }
        } else {
            var entity = tools.hoveredEntity(mx, my);
            if (entity == null) return;
            drawEntity(batch, entity, tools.deleting(), parentAlpha, 0, 0);
        }
        batch.setPackedColor(color);
    }

    private void bounds(float x, float y, float width, float height) {
        project(origin, x - width / 2, y + height / 2);
        project(end, x + width / 2, y - height / 2);
    }

    private void drawEntity(Batch batch, Entity entity, boolean deleting, float alpha, float dx, float dy) {
        var transform = entity.get(TransformComponent.class);
        var sprite = BodySpriteSystem.renderedSprite(entity);
        if (transform == null || sprite == null) return;
        int width = 0;
        int height = 0;
        for (var layer : sprite.layers()) {
            var region = sprites.frame(layer.sprite(), transform.direction());
            if (deleting) {
                width = Math.max(width, region.getRegionWidth());
                height = Math.max(height, region.getRegionHeight());
                continue;
            }
            bounds(transform.x() + dx, transform.y() + dy, region.getRegionWidth(), region.getRegionHeight());
            int rgb = layer.rgb();
            batch.setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, alpha * 0.7f);
            // World sprite regions are flipped for the downward-facing game camera.
            sprites.draw(batch, layer.sprite(), transform, region, origin.x, end.y, end.x - origin.x, origin.y - end.y);
        }
        if (deleting) {
            bounds(transform.x(), transform.y(), width, height);
            highlight(batch, alpha, danger);
        }
    }

    private void highlight(Batch batch, float alpha, Drawable paint) {
        float x = origin.x;
        float y = origin.y;
        float width = end.x - x;
        float height = end.y - y;
        float line = Math.min(2, Math.min(width, height) / 4);
        batch.setColor(1, 1, 1, alpha * 0.25f);
        paint.draw(batch, x, y, width, height);
        batch.setColor(1, 1, 1, alpha);
        paint.draw(batch, x, y, width, line);
        paint.draw(batch, x, y + height - line, width, line);
        paint.draw(batch, x, y, line, height);
        paint.draw(batch, x + width - line, y, line, height);
    }
}
