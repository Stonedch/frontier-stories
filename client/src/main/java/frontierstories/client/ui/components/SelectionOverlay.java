package frontierstories.client.ui.components;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.input.SquadInput;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.localization.Localization;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.systems.sprites.BodySpriteSystem;
import frontierstories.client.presentation.systems.sprites.SpriteRegistry;
import frontierstories.common.components.GardenBedComponent;
import frontierstories.common.components.MineableComponent;
import frontierstories.common.components.NameComponent;
import frontierstories.common.components.SquadComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.TileMap;

public final class SelectionOverlay extends Actor {
    private final PresentationContext context;

    private final Drawable mining;

    private final Drawable cancelOrders;

    private final SquadInput input;

    private final SquadSelection selection;

    private final SpriteRegistry sprites;

    private final Drawable accent;

    private final Vector2 first = new Vector2();

    private final Vector2 last = new Vector2();

    private final Color fontColor = new Color();

    public SelectionOverlay(PresentationContext context, SquadInput input, SquadSelection selection, SpriteRegistry sprites) {
        this.context = context;
        this.input = input;
        this.selection = selection;
        this.sprites = sprites;
        var stage = context.stage();
        accent = stage.theme().swatch(stage.settings().color("accent"));
        mining = stage.theme().swatch("#FFCA55");
        cancelOrders = stage.theme().swatch(stage.settings().color("danger"));
        setTouchable(Touchable.disabled);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float color = batch.getPackedColor();
        var roster = selection.roster();
        for (var entity : context.entityRegistry().entities()) {
            var squad = entity.get(SquadComponent.class);
            if (squad != null && roster.owns(entity) && roster.squads().contains(squad)) drawName(batch, entity, parentAlpha);
            var wall = entity.get(MineableComponent.class);
            var garden = entity.get(GardenBedComponent.class);
            if ((wall == null || wall.orderedBy() == null) && (garden == null || garden.orderedBy() == null)) continue;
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

    private void drawName(Batch batch, Entity unit, float alpha) {
        var name = unit.get(NameComponent.class);
        var position = unit.get(TransformComponent.class);
        var sprite = BodySpriteSystem.renderedSprite(unit);
        if (name == null || position == null || sprite == null) return;
        int height = 0;
        for (var layer : sprite.layers()) {
            height = Math.max(height, sprites.frame(layer.sprite(), position.direction()).getRegionHeight());
        }
        project(first.set(position.x(), position.y() - height / 2f));
        if (first.x < 0 || first.x > getStage().getWidth() || first.y < 0 || first.y > getStage().getHeight()) return;
        var style = context.stage().theme().smallLabel;
        var font = style.font;
        fontColor.set(font.getColor());
        float x = Math.round(first.x);
        float y = Math.round(first.y + font.getCapHeight() + 4);
        var text = Localization.displayName(name.nickname());
        font.setColor(0, 0, 0, alpha);
        font.draw(batch, text, x + 1, y - 1, 0, Align.center, false);
        var tint = selection.members().contains(unit) ? context.stage().theme().accent.checkedFontColor : style.fontColor;
        font.setColor(tint.r, tint.g, tint.b, tint.a * alpha);
        font.draw(batch, text, x, y, 0, Align.center, false);
        font.setColor(fontColor);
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
