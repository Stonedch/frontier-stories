package com.stonedch.frontierstories.render.background;

import com.badlogic.gdx.utils.JsonValue;

import static com.stonedch.frontierstories.render.background.BackgroundSprites.wrap;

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

    BackgroundStars(BackgroundSprites sprites, JsonValue settings) {
        this.sprites = sprites;
        tileWidth = settings.getFloat("tileWidth");
        tileHeight = settings.getFloat("tileHeight");
        twinklePeriod = settings.getFloat("twinklePeriod");
        twinklePeriodStep = settings.getFloat("twinklePeriodStep");
        pulsarPeriod = settings.getFloat("pulsarPeriod");
        pulsarPeriodStep = settings.getFloat("pulsarPeriodStep");
        binaryPeriod = settings.getFloat("binaryPeriod");
        binaryPeriodStep = settings.getFloat("binaryPeriodStep");
        systemStarPeriod = settings.getFloat("systemStarPeriod");
        if (!(tileWidth > 0 && tileHeight > 0) || !Float.isFinite(tileWidth) || !Float.isFinite(tileHeight)) {
            throw new IllegalArgumentException("Background tile dimensions must be positive and finite");
        }
    }

    void loadTextures(JsonValue layer) {
        var systems = layer.get("systems");
        if (systems != null) {
            for (var system : systems) {
                for (var planet : system.get("planets")) {
                    sprites.texture(planet);
                }
            }
        }
    }

    void draw(JsonValue layer, float originX, float originY, float width, float height, float time) {
        if (!layer.has("twinkles")) {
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

    private void drawStars(JsonValue layer, float x, float y, float time) {
        for (var point : layer.get("twinkles")) {
            float px = point.getFloat(0);
            int py = point.getInt(1);
            float period = twinklePeriod + py % 9 * twinklePeriodStep;
            float wave = 0.5f + 0.5f * sin(TAU * (time / period + px / tileWidth));
            sprites.rect(x + px - 1, y + py - 1, 3, 3, 0x7e86bf, 0.2f * wave * wave * wave);
            sprites.rect(x + px, y + py, 1, 1, 0xb4bfff, 0.75f * wave * wave);
        }
        var pulsars = layer.get("pulsars");
        if (pulsars != null) {
            int index = 0;
            for (var point : pulsars) {
                float angle = TAU * time / (pulsarPeriod + index * pulsarPeriodStep) + index * 1.2f;
                drawPulsar(x + point.getFloat(0), y + point.getFloat(1), angle);
                index++;
            }
        }
        var binaries = layer.get("binaries");
        if (binaries != null) {
            int index = 0;
            for (var point : binaries) {
                float angle = TAU * time / (binaryPeriod + index % 8 * binaryPeriodStep) + index * 2.4f;
                float dx = cos(angle) * (3 + index % 3);
                float dy = sin(angle) * (3 + index % 3) * 0.65f;
                float cx = x + point.getFloat(0);
                float cy = y + point.getFloat(1);
                sprites.rect(cx + dx * 0.75f - 1, cy + dy * 0.75f - 1, 3, 3, 0xd29a70, 0.19f);
                sprites.rect(cx + dx * 0.75f, cy + dy * 0.75f, 1, 1, 0xedc892, 0.95f);
                sprites.rect(cx - dx * 1.25f, cy - dy * 1.25f, 1, 1, 0xa3baf4, 0.8f);
                index++;
            }
        }
        var systems = layer.get("systems");
        if (systems != null) {
            for (var system : systems) {
                drawSolarSystem(system, x, y, time);
            }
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

    private void drawSolarSystem(JsonValue system, float x, float y, float time) {
        var center = system.get("center");
        float cx = x + center.getFloat(0);
        float cy = y + center.getFloat(1);
        float tilt = system.getFloat("tilt");
        float inclination = system.getFloat("inclination");
        for (var planet : system.get("planets")) {
            float period = planet.getFloat("period");
            float angle = TAU * (time % period) / period + planet.getFloat("phase");
            float radius = planet.getFloat("radius");
            float dx = cos(angle) * radius;
            float dy = sin(angle) * radius * inclination;
            sprites.drawCentered(sprites.texture(planet), cx + dx * cos(tilt) - dy * sin(tilt),
                cy + dx * sin(tilt) + dy * cos(tilt));
        }
        var stars = system.get("stars");
        int index = 0;
        for (var star : stars) {
            float angle = TAU * ((time % systemStarPeriod) / systemStarPeriod + (float) index++ / stars.size);
            float radius = stars.size == 1 ? 0 : 7;
            float sx = cx + cos(angle) * radius;
            float sy = cy + sin(angle) * radius * 0.62f;
            int color = Integer.parseInt(star.asString(), 16);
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
