package com.stonedch.frontierstories.render.unit;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.stonedch.frontierstories.data.prototype.RacePrototype;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;

import java.util.ArrayList;
import java.util.List;

public final class UnitPortrait {
    private static final int FRAME_SIZE = 32;
    private final UiDrawables drawables;

    public UnitPortrait(UiDrawables drawables) {
        this.drawables = drawables;
    }
    private final Color skin = new Color();
    private final Color eyes = new Color();
    private final Color shaded = new Color();
    private String skinHex;
    private String eyeHex;

    public static List<Pixel> loadPixels(RacePrototype race) {
        var sheet = new Pixmap(Gdx.files.classpath(race.portrait()));
        try {
            var pixels = new ArrayList<Pixel>();
            var color = new Color();
            int defaultEyes = Color.rgba8888(Color.valueOf(race.defaultEyes()));
            float skinLight = luminance(Color.valueOf(race.defaultSkin()));
            for (int y = 0; y < FRAME_SIZE; y++) {
                for (int x = 0; x < FRAME_SIZE; x++) {
                    int rgba = sheet.getPixel(x, y);
                    Color.rgba8888ToColor(color, rgba);
                    if (color.a > 0f) {
                        float shade = color.r > color.g && color.g > color.b
                            ? Math.min(1f, luminance(color) / skinLight) : -1f;
                        pixels.add(new Pixel(x, FRAME_SIZE - 1 - y, color.cpy(), rgba == defaultEyes, shade));
                    }
                }
            }
            return List.copyOf(pixels);
        } finally {
            sheet.dispose();
        }
    }

    public void draw(Batch batch, List<Pixel> pixels, RacePrototype race, String skinColor, String eyeColor,
                     int widthPercent, int heightPercent, float x, float y, float boxWidth, float boxHeight,
                     float parentAlpha) {
        float scale = Math.min(boxWidth, boxHeight) / (FRAME_SIZE * 1.25f);
        float width = scale * widthPercent / 100f;
        float height = scale * heightPercent / 100f;
        float left = x + (boxWidth - FRAME_SIZE * width) / 2f;
        float bottom = y + (boxHeight - FRAME_SIZE * height) / 2f;
        drawPixels(batch, pixels, race, skinColor, eyeColor, left, bottom, width, height, parentAlpha);
    }

    public void drawFitted(Batch batch, List<Pixel> pixels, Bounds bounds, RacePrototype race,
                           String skinColor, String eyeColor, int widthPercent, int heightPercent,
                           float x, float y, float boxWidth, float boxHeight, float parentAlpha) {
        float aspect = (float) widthPercent / heightPercent;
        float height = Math.min(boxWidth / (bounds.width() * aspect), boxHeight / bounds.height());
        float width = height * aspect;
        float left = x + (boxWidth - bounds.width() * width) / 2f - bounds.x() * width;
        float bottom = y + (boxHeight - bounds.height() * height) / 2f - bounds.y() * height;
        drawPixels(batch, pixels, race, skinColor, eyeColor, left, bottom, width, height, parentAlpha);
    }

    private void drawPixels(Batch batch, List<Pixel> pixels, RacePrototype race, String skinColor, String eyeColor,
                            float left, float bottom, float width, float height, float parentAlpha) {
        if (!skinColor.equals(skinHex)) {
            skinHex = skinColor;
            skin.set(Color.valueOf(skinHex));
        }
        if (!eyeColor.equals(eyeHex)) {
            eyeHex = eyeColor;
            eyes.set(Color.valueOf(eyeHex));
        }
        boolean tintSkin = !race.defaultSkin().equalsIgnoreCase(skinHex);
        for (var pixel : pixels) {
            Color color = pixel.color();
            if (pixel.eye()) {
                color = eyes;
            } else if (tintSkin && pixel.shade() >= 0f) {
                shaded.set(skin.r * pixel.shade(), skin.g * pixel.shade(), skin.b * pixel.shade(), color.a);
                color = shaded;
            }
            drawables.rectangle(batch, left + pixel.x() * width, bottom + pixel.y() * height,
                width, height, color, parentAlpha);
        }
    }

    private static float luminance(Color color) {
        return 0.2126f * color.r + 0.7152f * color.g + 0.0722f * color.b;
    }

    public record Pixel(int x, int y, Color color, boolean eye, float shade) {}

    public record Bounds(int x, int y, int width, int height) {
        public static Bounds of(List<Pixel> pixels) {
            if (pixels.isEmpty()) {
                return new Bounds(0, 0, FRAME_SIZE, FRAME_SIZE);
            }
            int left = FRAME_SIZE;
            int bottom = FRAME_SIZE;
            int right = 0;
            int top = 0;
            for (var pixel : pixels) {
                left = Math.min(left, pixel.x());
                bottom = Math.min(bottom, pixel.y());
                right = Math.max(right, pixel.x() + 1);
                top = Math.max(top, pixel.y() + 1);
            }
            return new Bounds(left, bottom, right - left, top - bottom);
        }
    }
}
