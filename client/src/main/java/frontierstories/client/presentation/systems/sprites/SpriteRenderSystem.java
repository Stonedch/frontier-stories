package frontierstories.client.presentation.systems.sprites;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.PresentationSystem;
import frontierstories.client.presentation.systems.LightingSystem;
import frontierstories.common.components.DoorComponent;
import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.OpenOnPassageComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.MiningSystem;
import frontierstories.common.simulation.MovementSystem;
import frontierstories.common.simulation.TileMap.Cell;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.WeakHashMap;

import static frontierstories.common.simulation.MovementCollision.UNIT_HALF_SIZE;
import static frontierstories.common.simulation.TileMap.SIZE;

public final class SpriteRenderSystem extends PresentationSystem {
    private final SpriteBatch batch = new SpriteBatch();

    private final ArrayList<Runnable> foreground = new ArrayList<>();

    private final HashSet<Cell> occupied = new HashSet<>();

    private final WeakHashMap<Entity, Float> doorProgress = new WeakHashMap<>();

    private final SpriteRegistry sprites;

    private final LightingSystem lighting;

    public SpriteRenderSystem(PresentationContext context, SpriteRegistry sprites, LightingSystem lighting) {
        super(context);
        this.lighting = lighting;
        this.sprites = sprites;
    }

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        sprites.advance(delta);
        occupied.clear();
        for (var entity : lighting.chunks().active()) {
            if (entity.get(MovementComponent.class) == null) continue;
            var position = entity.get(TransformComponent.class);
            if (position == null) continue;
            var first = Cell.at(position.x() - UNIT_HALF_SIZE, position.y() - UNIT_HALF_SIZE);
            for (int y = first.y(); y * SIZE < position.y() + UNIT_HALF_SIZE; y++) {
                for (int x = first.x(); x * SIZE < position.x() + UNIT_HALF_SIZE; x++) {
                    occupied.add(new Cell(x, y));
                }
            }
        }
        batch.setProjectionMatrix(context().viewport().getCamera().combined);
        batch.begin();
        for (var entity : lighting.chunks().visible()) {
            var sprite = BodySpriteSystem.renderedSprite(entity);
            var transform = entity.get(TransformComponent.class);
            if (sprite == null || transform == null) continue;
            var light = lighting.tint(transform.x(), transform.y());
            var mining = entity.get(MiningSystem.Task.class);
            var rest = entity.get(MovementSystem.Rest.class);
            boolean lying = rest != null && rest.lying(entity);
            float offsetX = 0;
            float offsetY = 0;
            if (mining != null && mining.elapsed() > 0) {
                float dx = mining.cell().centerX() - transform.x();
                float dy = mining.cell().centerY() - transform.y();
                float distance = (float) Math.hypot(dx, dy);
                if (distance > 0) {
                    float scale = strikeOffset(mining.elapsed()) / distance;
                    offsetX = dx * scale;
                    offsetY = dy * scale;
                }
            }
            var passage = entity.get(OpenOnPassageComponent.class);
            var door = entity.get(DoorComponent.class);
            boolean open = (passage != null || door != null) && occupied.contains(Cell.at(transform.x(), transform.y()));
            for (var layer : sprite.layers()) {
                var id = layer.sprite();
                float time = -1;
                if (layer == sprite.layers().getFirst()) {
                    if (door != null) {
                        var transition = open ? door.openingSprite() : door.closingSprite();
                        float duration = sprites.duration(transition);
                        float progress = advanceDoor(entity, open, duration, delta);
                        if (progress == 1) {
                            id = door.openSprite();
                        } else if (progress > 0) {
                            id = transition;
                            time = (open ? progress : 1 - progress) * duration;
                        }
                    } else if (open) {
                        id = passage.openSprite();
                    }
                }
                var region = time < 0 ? sprites.frame(id, transform.direction())
                    : sprites.frame(id, transform.direction(), time);
                var tint = sprites.unshaded(id) ? Color.WHITE : light;
                int rgb = layer.rgb();
                batch.setColor(tint.r * (rgb >> 16 & 255) / 255f, tint.g * (rgb >> 8 & 255) / 255f,
                    tint.b * (rgb & 255) / 255f, 1);
                float width = region.getRegionWidth();
                float height = region.getRegionHeight();
                var wall = sprites.wall(id);
                int handOffset = BodySpriteSystem.handOffset(entity, layer, transform.direction());
                float x = transform.x() - width / 2 + handOffset;
                float y = transform.y() - height / 2;
                if (!lighting.chunks().intersects(x + offsetX, y + offsetY, width, height)) continue;
                if (lying) {
                    float color = batch.getPackedColor();
                    foreground.add(() -> {
                        batch.setPackedColor(color);
                        batch.draw(region, x, y, width / 2 - handOffset, height / 2, width, height, 1, 1, 90);
                    });
                } else if ((offsetX != 0 || offsetY != 0) && wall == null) {
                    // Rotate the body and held tool together around the feet.
                    batch.draw(region, x + offsetX, y + offsetY, width / 2 - handOffset, height / 2 + 12, width, height, 1, 1, offsetX);
                } else if (wall == null) {
                    batch.draw(region, x, y, width, height);
                } else {
                    var cell = Cell.at(transform.x(), transform.y());
                    if (wall.foreground) {
                        float color = batch.getPackedColor();
                        foreground.add(() -> {
                            batch.setPackedColor(color);
                            wall.drawLit(batch, sprites.neighbors(), cell, x, y, width, height, lighting.blocks(cell), rgb);
                        });
                    } else {
                        wall.drawLit(batch, sprites.neighbors(), cell, x, y, width, height, lighting.blocks(cell), rgb);
                    }
                }
            }
        }
        foreground.forEach(Runnable::run);
        foreground.clear();
        batch.end();
    }

    private float advanceDoor(Entity entity, boolean open, float duration, float delta) {
        float progress = doorProgress.getOrDefault(entity, 0f);
        if (progress == (open ? 1 : 0)) return progress;
        float step = duration > 0 ? delta / duration : 1;
        progress = open ? Math.min(1, progress + step) : Math.max(0, progress - step);
        if (progress == 0) doorProgress.remove(entity);
        else doorProgress.put(entity, progress);
        return progress;
    }

    private static float strikeOffset(float elapsed) {
        float phase = elapsed * 1.5f % 1f;
        if (phase < 0.45f) {
            float t = phase / 0.45f;
            return -4f * t * t * (3 - 2 * t);
        }
        if (phase < 0.57f) {
            float t = (phase - 0.45f) / 0.12f;
            return -4f + 12f * t * t;
        }
        float t = (1f - phase) / 0.43f;
        return 8f * t * t;
    }

    @Override
    public void dispose() {
        batch.dispose();
    }
}
