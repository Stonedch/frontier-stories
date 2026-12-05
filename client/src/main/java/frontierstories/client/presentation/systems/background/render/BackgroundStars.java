package frontierstories.client.presentation.systems.background.render;

import frontierstories.client.presentation.systems.background.render.BackdropData.Layer;
import frontierstories.client.presentation.systems.background.render.BackdropData.Settings;
import frontierstories.client.presentation.systems.background.render.BackdropData.SolarSystem;

import static frontierstories.client.presentation.systems.background.render.BackgroundSprites.wrap;

final class BackgroundStars {
    private static final float TAU = (float) (2 * Math.PI);
    private static final float DRAW_MARGIN = 110;

    private final BackgroundSprites sprites;
    private final float tileWidth;
    private final float tileHeight;
    private final float twinklePeriod;
    private final float twinklePeriodStep;
    private final float pulsarPeriod;
    private final float pulsarPeriodStep;
    private final float binaryPeriod;
    private final float binaryPeriodStep;
    private final float systemStarPeriod;

    BackgroundStars(BackgroundSprites sprites, Settings settings) {
        this.sprites = sprites;
        tileWidth = settings.tileWidth();
        tileHeight = settings.tileHeight();
        twinklePeriod = settings.twinklePeriod();
        twinklePeriodStep = settings.twinklePeriodStep();
        pulsarPeriod = settings.pulsarPeriod();
        pulsarPeriodStep = settings.pulsarPeriodStep();
        binaryPeriod = settings.binaryPeriod();
        binaryPeriodStep = settings.binaryPeriodStep();
        systemStarPeriod = settings.systemStarPeriod();
    }

    void draw(Layer layer, float originX, float originY, float width, float height, float time) {
        if (!layer.drawsStars()) {
            return;
        }
        float firstX = wrap(originX + DRAW_MARGIN, tileWidth) - DRAW_MARGIN - tileWidth;
        float firstY = wrap(originY + DRAW_MARGIN, tileHeight) - DRAW_MARGIN - tileHeight;
        for (float x = firstX; x < width + DRAW_MARGIN; x += tileWidth) {
            for (float y = firstY; y < height + DRAW_MARGIN; y += tileHeight) {
                drawStars(layer, x, y, time);
            }
        }
    }

    private void drawStars(Layer layer, float x, float y, float time) {
        for (var point : layer.twinkles()) {
            float px = point.x();
            int py = point.y();
            float period = twinklePeriod + py % 9 * twinklePeriodStep;
            float wave = 0.5f + 0.5f * sin(TAU * (time / period + px / tileWidth));
            sprites.rect(x + px - 1, y + py - 1, 3, 3, 0x7e86bf, 0.2f * wave * wave * wave);
            sprites.rect(x + px, y + py, 1, 1, 0xb4bfff, 0.75f * wave * wave);
        }
        int pulsarIndex = 0;
        for (var point : layer.pulsars()) {
            float angle = TAU * time / (pulsarPeriod + pulsarIndex * pulsarPeriodStep) + pulsarIndex * 1.2f;
            drawPulsar(x + point.x(), y + point.y(), angle);
            pulsarIndex++;
        }
        int binaryIndex = 0;
        for (var point : layer.binaries()) {
            float angle = TAU * time / (binaryPeriod + binaryIndex % 8 * binaryPeriodStep) + binaryIndex * 2.4f;
            float dx = cos(angle) * (3 + binaryIndex % 3);
            float dy = sin(angle) * (3 + binaryIndex % 3) * 0.65f;
            float cx = x + point.x();
            float cy = y + point.y();
            sprites.rect(cx + dx * 0.75f - 1, cy + dy * 0.75f - 1, 3, 3, 0xd29a70, 0.19f);
            sprites.rect(cx + dx * 0.75f, cy + dy * 0.75f, 1, 1, 0xedc892, 0.95f);
            sprites.rect(cx - dx * 1.25f, cy - dy * 1.25f, 1, 1, 0xa3baf4, 0.8f);
            binaryIndex++;
        }
        for (var system : layer.systems()) {
            drawSolarSystem(system, x, y, time);
        }
    }

    private void drawPulsar(float x, float y, float angle) {
        float dx = cos(angle);
        float dy = sin(angle);
        float longest = Math.max(Math.abs(dx), Math.abs(dy));
        float strength = 0.44f + 0.20f * cos(angle * 2);
        for (int step = 1; step <= 8; step++) {
            float offsetX = dx * step / longest;
            float offsetY = dy * step / longest;
            float alpha = strength * (1 - step / 9f);
            sprites.rect(x + offsetX, y + offsetY, 1, 1, 0xa7cbf4, alpha);
            sprites.rect(x - offsetX, y - offsetY, 1, 1, 0xa7cbf4, alpha);
        }
        sprites.rect(x - 1, y - 1, 3, 3, 0xa7cbf4, 0.22f);
        sprites.rect(x, y, 1, 1, 0xd6ebff, 0.9f);
    }

    private void drawSolarSystem(SolarSystem system, float x, float y, float time) {
        var center = system.center();
        float cx = x + center.x();
        float cy = y + center.y();
        float tilt = system.tilt();
        float inclination = system.inclination();
        for (var planet : system.planets()) {
            float period = planet.period();
            float angle = TAU * (time % period) / period + planet.phase();
            float radius = planet.radius();
            float dx = cos(angle) * radius;
            float dy = sin(angle) * radius * inclination;
            sprites.drawCentered(sprites.texture(planet.texture()), cx + dx * cos(tilt) - dy * sin(tilt),
                cy + dx * sin(tilt) + dy * cos(tilt));
        }
        var stars = system.stars();
        int index = 0;
        for (int color : stars) {
            float angle = TAU * ((time % systemStarPeriod) / systemStarPeriod + (float) index++ / stars.size());
            float radius = stars.size() == 1 ? 0 : 7;
            float sx = cx + cos(angle) * radius;
            float sy = cy + sin(angle) * radius * 0.62f;
            sprites.rect(sx - 3, sy - 3, 7, 7, color, 0.15f);
            sprites.rect(sx - 2, sy - 1, 5, 3, color, 0.75f);
            sprites.rect(sx - 1, sy - 2, 3, 5, color, 0.75f);
            sprites.rect(sx, sy, 1, 1, lighten(color), 1);
        }
    }

    private static int lighten(int rgb) {
        int red = rgb >> 16 & 255;
        int green = rgb >> 8 & 255;
        int blue = rgb & 255;
        return Math.round(red + (255 - red) * 0.28f) << 16
            | Math.round(green + (255 - green) * 0.28f) << 8
            | Math.round(blue + (255 - blue) * 0.28f);
    }

    private static float sin(float angle) {
        return (float) Math.sin(angle);
    }

    private static float cos(float angle) {
        return (float) Math.cos(angle);
    }
}
