package frontierstories.client.presentation.systems.background.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Function;

record BackdropData(Settings settings, List<Layer> layers, List<DriftingObject> objects) {
    static BackdropData queueAssets(AssetManager assets) {
        var root = new JsonReader().parse(Gdx.files.classpath("data/backgrounds/backdrop.json"));
        var data = new BackdropData(readSettings(root.get("settings")), readList(root.get("layers"), BackdropData::readLayer),
            readList(root.get("objects"), BackdropData::readObject));
        var textures = new LinkedHashSet<String>();
        for (var layer : data.layers()) {
            textures.add(layer.texture());
            for (var system : layer.systems()) {
                for (var planet : system.planets()) {
                    textures.add(planet.texture());
                }
            }
        }
        for (var object : data.objects()) {
            if (object.texture() != null) {
                textures.add(object.texture());
            }
        }
        for (String texture : textures) {
            assets.load(texture, Texture.class);
        }
        return data;
    }

    private static Settings readSettings(JsonValue value) {
        return new Settings(positiveFloat(value, "tileWidth"), positiveFloat(value, "tileHeight"),
            positiveFloat(value, "updatesPerSecond"), value.getFloat("twinklePeriod"), value.getFloat("twinklePeriodStep"),
            value.getFloat("pulsarPeriod"), value.getFloat("pulsarPeriodStep"), value.getFloat("binaryPeriod"),
            value.getFloat("binaryPeriodStep"), value.getFloat("systemStarPeriod"), value.getFloat("satelliteFlashPeriod"),
            value.getFloat("satelliteFlashDuration"));
    }

    private static Layer readLayer(JsonValue value) {
        var velocity = value.get("velocity");
        return new Layer(texturePath(value), value.getFloat("slowness"),
            velocity == null ? new Point(0f, 0f) : point(velocity), value.has("twinkles"),
            readList(value.get("twinkles"), item -> new Twinkle(item.getFloat(0), item.getInt(1))),
            readList(value.get("pulsars"), BackdropData::point), readList(value.get("binaries"), BackdropData::point),
            readList(value.get("systems"), BackdropData::readSystem));
    }

    private static SolarSystem readSystem(JsonValue value) {
        return new SolarSystem(point(value.get("center")), value.getFloat("tilt"), value.getFloat("inclination"),
            readList(value.get("planets"), BackdropData::readPlanet),
            readList(value.get("stars"), star -> Integer.parseInt(star.asString(), 16)));
    }

    private static Planet readPlanet(JsonValue value) {
        return new Planet(texturePath(value), value.getFloat("period"), value.getFloat("phase"), value.getFloat("radius"));
    }

    private static DriftingObject readObject(JsonValue value) {
        String texture = value.has("texture") ? texturePath(value) : null;
        boolean meteor = texture == null && value.getString("kind").equals("meteor");
        return new DriftingObject(point(value.get("start")), point(value.get("velocity")), texture, meteor);
    }

    private static Point point(JsonValue value) {
        return new Point(value.getFloat(0), value.getFloat(1));
    }

    private static String texturePath(JsonValue value) {
        return "assets/sprites/backgrounds/" + value.getString("texture");
    }

    private static float positiveFloat(JsonValue data, String name) {
        float value = data.getFloat(name);
        if (!Float.isFinite(value) || value <= 0f) {
            throw new IllegalArgumentException(name + " must be positive and finite");
        }
        return value;
    }

    private static <T> List<T> readList(JsonValue values, Function<JsonValue, T> read) {
        if (values == null) {
            return List.of();
        }
        var result = new ArrayList<T>(values.size);
        for (var value : values) {
            result.add(read.apply(value));
        }
        return List.copyOf(result);
    }

    public record Settings(float tileWidth, float tileHeight, float updatesPerSecond, float twinklePeriod,
                           float twinklePeriodStep, float pulsarPeriod, float pulsarPeriodStep, float binaryPeriod,
                           float binaryPeriodStep, float systemStarPeriod, float satelliteFlashPeriod,
                           float satelliteFlashDuration) {}

    public record Layer(String texture, float slowness, Point velocity, boolean drawsStars, List<Twinkle> twinkles,
                        List<Point> pulsars, List<Point> binaries, List<SolarSystem> systems) {}

    public record SolarSystem(Point center, float tilt, float inclination, List<Planet> planets, List<Integer> stars) {}

    public record Planet(String texture, float period, float phase, float radius) {}

    public record Point(float x, float y) {}

    public record Twinkle(float x, int y) {}

    public record DriftingObject(Point start, Point velocity, String texture, boolean meteor) {}
}
