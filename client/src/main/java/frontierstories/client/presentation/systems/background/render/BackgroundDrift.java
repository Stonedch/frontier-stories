package frontierstories.client.presentation.systems.background.render;

import frontierstories.client.presentation.systems.background.render.BackdropData.DriftingObject;
import frontierstories.client.presentation.systems.background.render.BackdropData.Settings;

import java.util.List;

import static frontierstories.client.presentation.systems.background.render.BackgroundSprites.wrap;

final class BackgroundDrift {
    private final BackgroundSprites sprites;
    private final float tileWidth;
    private final float tileHeight;
    private final float satelliteFlashPeriod;
    private final float satelliteFlashDuration;
    private final List<DriftingObject> objects;

    BackgroundDrift(BackgroundSprites sprites, List<DriftingObject> objects, Settings settings) {
        this.sprites = sprites;
        tileWidth = settings.tileWidth();
        tileHeight = settings.tileHeight();
        satelliteFlashPeriod = settings.satelliteFlashPeriod();
        satelliteFlashDuration = settings.satelliteFlashDuration();
        this.objects = objects;
    }

    void draw(float width, float height, float cameraX, float cameraY, float time) {
        for (var object : objects) {
            drawDriftingObject(object, width, height, cameraX, cameraY, time);
        }
    }

    private void drawDriftingObject(DriftingObject object, float width, float height,
                                    float cameraX, float cameraY, float time) {
        var start = object.start();
        var velocity = object.velocity();
        float dx = velocity.x();
        float dy = velocity.y();
        float x = start.x() + dx * time + width * 0.5f - cameraX;
        float y = start.y() + dy * time + height * 0.5f - cameraY;
        var texture = object.texture() == null ? null : sprites.texture(object.texture());
        float marginX = texture == null ? 13 : texture.getWidth() * 0.5f + 1;
        float marginY = texture == null ? 13 : texture.getHeight() * 0.5f + 1;
        for (float px = wrap(x + marginX, tileWidth) - marginX; px < width + marginX; px += tileWidth) {
            for (float py = wrap(y + marginY, tileHeight) - marginY; py < height + marginY; py += tileHeight) {
                if (texture != null) {
                    sprites.drawCentered(texture, px, py);
                } else if (object.meteor()) {
                    drawMeteor(px, py, dx, dy);
                } else {
                    drawSatellite(px, py, time + start.x() * 0.02f);
                }
            }
        }
    }

    private void drawMeteor(float x, float y, float dx, float dy) {
        float longest = Math.max(Math.abs(dx), Math.abs(dy));
        for (int step = 12; step > 0; step--) {
            sprites.rect(x - dx * step / longest, y - dy * step / longest, 1, 1, 0x7e86bf,
                0.35f * (1 - step / 13f));
        }
        sprites.rect(x, y, 1, 1, 0x7e86bf, 0.5f);
    }

    private void drawSatellite(float x, float y, float phase) {
        sprites.rect(x - 7, y, 15, 1, 0x485565, 1);
        for (int wing = -7; wing <= 3; wing += 10) {
            sprites.rect(x + wing, y - 1, 5, 3, 0x303f60, 1);
            sprites.rect(x + wing, y - 1, 5, 1, 0x566585, 1);
            sprites.rect(x + wing + 2, y, 1, 1, 0x566585, 1);
        }
        sprites.rect(x - 2, y - 2, 5, 5, 0x73747f, 1);
        sprites.rect(x - 2, y - 2, 5, 1, 0xa3a0a1, 1);
        sprites.rect(x, y - 4, 1, 2, 0x73747f, 1);
        sprites.rect(x + 1, y, 1, 1, phase % satelliteFlashPeriod < satelliteFlashDuration ? 0xf4ad88 : 0x654b56, 1);
    }
}
