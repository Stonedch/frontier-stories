package frontierstories.client.presentation.systems.background.render;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.JsonValue;

import java.util.Random;

final class BackgroundStars {
    private static final int WIDTH = 1920;

    private static final int HEIGHT = 1080;

    static Texture generate(JsonValue stars) {
        var image = new Pixmap(WIDTH, HEIGHT, Pixmap.Format.RGBA8888);
        try {
            image.setBlending(Pixmap.Blending.None);
            for (var group : stars) draw(image, group);
            return new Texture(image);
        } finally {
            image.dispose();
        }
    }

    private static void draw(Pixmap image, JsonValue group) {
        var random = new Random(group.getInt("seed"));
        int count = group.getInt("count");
        int color = Integer.parseInt(group.getString("color"), 16);
        int halo = Integer.parseInt(group.getString("halo", "0"), 16);
        int seed = group.getInt("mask", 0);
        float threshold = group.getFloat("threshold", 0);
        for (int attempt = 0, placed = 0; attempt < count + 9999 && placed < count; attempt++) {
            int x = random.nextInt(WIDTH);
            int y = random.nextInt(HEIGHT);
            if (seed != 0 && random.nextFloat() > density(x, y, seed, threshold)) continue;
            placed++;
            float brightness = random.nextFloat();
            if (halo != 0) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        add(image, (x + dx + WIDTH) % WIDTH, (y + dy + HEIGHT) % HEIGHT, halo, brightness);
                    }
                }
            }
            add(image, x, y, color, brightness);
        }
    }

    private static void add(Pixmap image, int x, int y, int rgb, float brightness) {
        int pixel = image.getPixel(x, y);
        int r = Math.min(255, (pixel >>> 24) + Math.round((rgb >> 16) * brightness));
        int g = Math.min(255, (pixel >> 16 & 255) + Math.round((rgb >> 8 & 255) * brightness));
        int b = Math.min(255, (pixel >> 8 & 255) + Math.round((rgb & 255) * brightness));
        image.drawPixel(x, y, r << 24 | g << 16 | b << 8 | Math.min(255, r + g + b));
    }

    private static double density(int x, int y, int seed, float threshold) {
        double value = 0;
        double frequency = 0.01;
        double amplitude = 1;
        double total = 0;
        for (int octave = 0; octave < 4; octave++) {
            value += noise(x * frequency, y * frequency, seed + octave) * amplitude;
            total += amplitude;
            frequency *= 1.5;
            amplitude *= 0.5;
        }
        double level = (value / total + 1) * 0.5;
        return Math.pow(Math.max(0, level - threshold) / (1 - threshold), 1 / 0.35);
    }

    private static double noise(double x, double y, int seed) {
        int ix = (int) x;
        int iy = (int) y;
        double u = x - ix;
        double v = y - iy;
        u = u * u * (3 - 2 * u);
        v = v * v * (3 - 2 * v);
        double top = sample(ix, iy, seed) * (1 - u) + sample(ix + 1, iy, seed) * u;
        double bottom = sample(ix, iy + 1, seed) * (1 - u) + sample(ix + 1, iy + 1, seed) * u;
        return top * (1 - v) + bottom * v;
    }

    private static double sample(int x, int y, int seed) {
        int hash = seed ^ x * 73856093 ^ y * 19349663;
        hash = (hash ^ (hash >>> 16)) * 0x7feb352d;
        hash = (hash ^ (hash >>> 15)) * 0x846ca68b;
        return (hash ^ (hash >>> 16)) / 2147483648.0;
    }
}
