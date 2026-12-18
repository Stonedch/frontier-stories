package frontierstories.client.presentation.systems.sprites;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.PresentationSystem;
import frontierstories.client.presentation.systems.LightingSystem;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.MiningSystem;
import frontierstories.common.simulation.TileMap.Cell;

public final class SpriteRenderSystem extends PresentationSystem {
    private final SpriteBatch batch = new SpriteBatch();

    private final SpriteRegistry sprites;

    private final LightingSystem lighting;

    public SpriteRenderSystem(PresentationContext context, SpriteRegistry sprites, LightingSystem lighting) {
        super(context);
        this.lighting = lighting;
        this.sprites = sprites;
    }

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        batch.setProjectionMatrix(context().viewport().getCamera().combined);
        batch.begin();
        for (var entity : entities) {
            var sprite = BodySpriteSystem.renderedSprite(entity);
            var transform = entity.get(TransformComponent.class);
            if (sprite == null || transform == null) continue;
            var tint = lighting.tint(transform.x(), transform.y());
            var mining = entity.get(MiningSystem.Task.class);
            float sway = mining == null ? 0 : 9f * (float) Math.sin(mining.elapsed() * Math.PI * 3);
            for (var layer : sprite.layers()) {
                var region = sprites.frame(layer.sprite(), transform.direction());
                int rgb = layer.rgb();
                batch.setColor(tint.r * (rgb >> 16 & 255) / 255f, tint.g * (rgb >> 8 & 255) / 255f,
                    tint.b * (rgb & 255) / 255f, 1);
                float width = region.getRegionWidth();
                float height = region.getRegionHeight();
                var wall = sprites.wall(layer.sprite());
                float x = transform.x() - width / 2;
                float y = transform.y() - height / 2;
                if (sway != 0 && wall == null) {
                    // Rotate the body and held tool together around the feet.
                    batch.draw(region, x, y, width / 2, height / 2 + 12, width, height, 1, 1, sway);
                } else if (wall == null) {
                    batch.draw(region, x, y, width, height);
                } else {
                    var cell = Cell.at(transform.x(), transform.y());
                    wall.drawLit(batch, sprites.neighbors(), cell, x, y, width, height, lighting.blocks(cell), rgb);
                }
            }
        }
        batch.end();
    }

    @Override
    public void dispose() {
        batch.dispose();
    }
}
