package frontierstories.client.presentation.systems;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.PresentationSystem;
import frontierstories.client.presentation.systems.sprites.BodySpriteSystem;
import frontierstories.common.components.ShadowComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.TileMap.Cell;

public final class ShadowRenderSystem extends PresentationSystem {
    private static final int PIXEL = 2;

    private final LightingSystem lighting;

    private final float contactIntensity;

    private final Vector2 direction = new Vector2();

    private final SpriteBatch batch = new SpriteBatch();

    private final Texture pixel;

    public ShadowRenderSystem(PresentationContext context, LightingSystem lighting, float contactIntensity) {
        super(context);
        this.contactIntensity = contactIntensity;
        this.lighting = lighting;
        var image = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        image.setColor(Color.WHITE);
        image.fill();
        pixel = new Texture(image);
        image.dispose();
    }

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        var camera = (OrthographicCamera) context().viewport().getCamera();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        for (var entity : lighting.chunks().active()) {
            var shadow = entity.get(ShadowComponent.class);
            if (shadow == null || shadow.opacity() == 0) continue;
            var position = entity.get(TransformComponent.class);
            if (position == null || BodySpriteSystem.renderedSprite(entity) == null) continue;
            float x = position.x();
            float y = position.y() + shadow.offsetY();
            float extent = shadow.length() + shadow.width();
            if (!camera.frustum.sphereInFrustum(x, y, 0, extent)) continue;
            float strength = lighting.shadowDirection(x, position.y(), direction);
            if (!lighting.receivesShadow(Cell.at(x, y))) continue;
            if (contactIntensity > 0) drawContact(x, y, shadow);
            if (strength > 0) draw(x, y, shadow, strength);
        }
        batch.end();
    }

    private void drawContact(float x, float y, ShadowComponent shadow) {
        float radius = shadow.width() * 0.65f;
        int half = (int) Math.ceil(radius / PIXEL);
        for (int row = -half; row < half; row++) {
            for (int col = -half; col < half; col++) {
                float dx = (col + 0.5f) * PIXEL;
                float dy = (row + 0.5f) * PIXEL;
                float weight = 1 - (dx * dx + 4 * dy * dy) / (radius * radius);
                if (weight <= 0 || !onFloor(x, y, dx, dy)) continue;
                batch.setColor(0, 0, 0, contactIntensity * weight);
                batch.draw(pixel, x + col * PIXEL, y + row * PIXEL, PIXEL, PIXEL);
            }
        }
    }

    private void draw(float x, float y, ShadowComponent shadow, float strength) {
        direction.nor();
        float radius = shadow.width() / 2;
        float length = shadow.length();
        float endX = direction.x * length;
        float endY = direction.y * length;
        int left = (int) Math.floor((Math.min(0, endX) - radius) / PIXEL);
        int top = (int) Math.floor((Math.min(0, endY) - radius) / PIXEL);
        for (int row = top; row * PIXEL <= Math.max(0, endY) + radius; row++) {
            for (int col = left; col * PIXEL <= Math.max(0, endX) + radius; col++) {
                float dx = (col + 0.5f) * PIXEL;
                float dy = (row + 0.5f) * PIXEL;
                float along = dx * direction.x + dy * direction.y;
                float across = (dx * direction.y - dy * direction.x) / radius;
                float axial = along < 0 ? along / (radius * 0.5f) : along / length;
                float edge = 1 - axial * axial - across * across;
                if (edge <= 0 || !onFloor(x, y, dx, dy)) continue;
                float alpha = shadow.opacity() * strength * Math.min(1, edge * 3) * (1 - 0.6f * Math.max(0, axial));
                batch.setColor(0, 0, 0, alpha);
                batch.draw(pixel, x + col * PIXEL, y + row * PIXEL, PIXEL, PIXEL);
            }
        }
    }

    private boolean onFloor(float x, float y, float dx, float dy) {
        int steps = (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / PIXEL);
        for (int i = 1; i <= steps; i++) {
            if (!lighting.receivesShadow(Cell.at(x + dx * i / steps, y + dy * i / steps))) return false;
        }
        return true;
    }

    @Override
    public void dispose() {
        pixel.dispose();
        batch.dispose();
    }
}
