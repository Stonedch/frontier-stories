package frontierstories.client.presentation.systems.sprites;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.assets.loaders.TextureLoader.TextureParameter;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.PixmapTextureData;
import com.badlogic.gdx.utils.JsonReader;
import frontierstories.common.Identifier;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.components.TransformComponent.Direction;
import frontierstories.common.prototypes.PrototypeRegistry;
import frontierstories.common.simulation.TileMap.Cell;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class SpriteRegistry {
    private static final String RIGHT_HAND = "inhand-right";

    private static final String LEFT_HAND = "inhand-left";

    private static final String FEET = "equipped-FEET";

    private static final String UNIFORM = "equipped-INNERCLOTHING";

    private static final String VOX_UNIFORM = UNIFORM + "-vox";

    private static final String GLOVES = "equipped-HAND";

    private static final String VOX_GLOVES = GLOVES + "-vox";

    private static final String HEAD = "equipped-HELMET";

    private static final String OUTER = "equipped-OUTERCLOTHING";

    private static final List<String> HEAD_VARIANTS = List.of("vox", "reptilian", "vulpkanin");

    private record Sprite(TextureRegion[] frames, float[] ends, boolean unshaded) {
        TextureRegion frame(Direction direction, double time) {
            if (frames.length == 1) return frames[0];
            int directionIndex = switch (direction) {
                case SOUTH -> 0;
                case NORTH -> 1;
                case EAST -> 2;
                case WEST -> 3;
            };
            if (ends == null) return frames[directionIndex];
            int offset = frames.length == ends.length ? 0 : directionIndex * ends.length;
            double phase = time % ends[ends.length - 1];
            for (int i = 0; i < ends.length; i++) {
                if (phase < ends[i]) return frames[offset + i];
            }
            return frames[offset + ends.length - 1];
        }
    }

    private double animationTime;

    private final Map<Identifier, Sprite> sprites = new HashMap<>();

    private final Map<Identifier, TileSprites> tiles = new HashMap<>();

    private final Map<Identifier, WallSprites> walls = new HashMap<>();

    private final Map<Cell, WallSprites> neighbors = new HashMap<>();

    public TileSprites tile(Identifier id) { return tiles.get(id); }

    public int maxSpriteSize() {
        int size = 0;
        for (var sprite : sprites.values()) {
            for (var frame : sprite.frames()) {
                size = Math.max(size, Math.max(frame.getRegionWidth(), frame.getRegionHeight()));
            }
        }
        return size;
    }

    private SpriteRegistry() { }

    public static Supplier<SpriteRegistry> queue(AssetManager assets, PrototypeRegistry prototypes) {
        var tiles = prototypes.tiles();
        tiles.forEach(tile -> TileSprites.queue(assets, tile));
        var config = new JsonReader().parse(Gdx.files.classpath("data/sprites/sprites.json"));
        var sheets = new HashMap<String, Rsi>();
        var walls = new HashMap<Identifier, Supplier<WallSprites>>();
        var sources = new HashMap<Identifier, Supplier<Sprite>>();
        for (var entry : config) {
            var id = Identifier.parse(entry.name);
            var rsi = entry.getString("rsi");
            var path = (rsi.startsWith("assets/") ? rsi : "assets/sprites/" + rsi) + "/";
            var sheet = sheets.computeIfAbsent(path, Rsi::new);
            var state = entry.getString("state");
            boolean unshaded = entry.getBoolean("unshaded", false);
            if (sources.putIfAbsent(id, () -> sheet.sprite(assets, state, unshaded)) != null) {
                throw new IllegalArgumentException("Duplicate sprite: " + id);
            }
            sheet.queue(assets, state);
            for (var equipped : List.of(RIGHT_HAND, LEFT_HAND, FEET, UNIFORM, GLOVES, OUTER)) {
                if (!sheet.directions.containsKey(equipped)) continue;
                var layer = equipmentLayer(id, equipped);
                sheet.queue(assets, equipped);
                if (sources.putIfAbsent(layer, () -> sheet.sprite(assets, equipped, false)) != null) {
                    throw new IllegalArgumentException("Duplicate sprite: " + layer);
                }
            }
            if (sheet.directions.containsKey(UNIFORM)) {
                sheet.queueSpeciesLayer(assets, UNIFORM, "vox", "jumpsuit");
                sources.put(equipmentLayer(id, VOX_UNIFORM), () -> sheet.sprite(assets, VOX_UNIFORM, false));
            }
            if (sheet.directions.containsKey(GLOVES)) {
                sheet.queueSpeciesLayer(assets, GLOVES, "vox", "hand");
                sources.put(equipmentLayer(id, VOX_GLOVES), () -> sheet.sprite(assets, VOX_GLOVES, false));
            }
            var headState = entry.getString("headState", HEAD);
            if (sheet.directions.containsKey(headState)) {
                sheet.queue(assets, headState);
                sources.put(equipmentLayer(id, HEAD), () -> sheet.sprite(assets, headState, unshaded));
                for (var species : HEAD_VARIANTS) {
                    var variant = headState + "-" + species;
                    sheet.queueSpeciesLayer(assets, headState, species, "head");
                    sources.put(equipmentLayer(id, HEAD + "-" + species), () -> sheet.sprite(assets, variant, unshaded));
                }
            }
            if (sheet.directions.containsKey(OUTER)) {
                for (var species : List.of("vox", "reptilian", "moth", "vulpkanin")) {
                    var variant = OUTER + "-" + species;
                    if (sheet.directions.containsKey(variant)) sheet.queue(assets, variant);
                    else if (species.equals("moth")) sheet.queueSpeciesLayer(assets, OUTER, species, "outerclothing");
                    else if (species.equals("vulpkanin")) sheet.queueSpeciesLayer(assets, OUTER, species, "outerwear");
                    else continue;
                    sources.put(equipmentLayer(id, variant), () -> sheet.sprite(assets, variant, false));
                }
            }
            if (entry.has("corners")) {
                var prefix = entry.getString("corners");
                for (int mask = 0; mask < 8; mask++) sheet.queue(assets, prefix + mask);
                boolean foreground = entry.getBoolean("foreground", false);
                walls.put(id, () -> new WallSprites(mask -> sheet.frames(assets, prefix + mask), foreground));
            }
        }
        return () -> {
            var registry = new SpriteRegistry();
            walls.forEach((id, source) -> registry.walls.put(id, source.get()));
            tiles.forEach(tile -> registry.tiles.put(tile.id(), new TileSprites(assets, tile)));
            sources.forEach((id, source) -> registry.sprites.put(id, source.get()));
            return registry;
        };
    }

    private static Identifier equipmentLayer(Identifier sprite, String state) {
        return new Identifier(sprite.namespace(), sprite.path() + "/" + state);
    }

    Identifier inHand(Identifier sprite, boolean right) {
        var id = equipmentLayer(sprite, right ? RIGHT_HAND : LEFT_HAND);
        return sprites.containsKey(id) ? id : null;
    }

    Identifier uniform(Identifier sprite, boolean vox) {
        var id = equipmentLayer(sprite, vox ? VOX_UNIFORM : UNIFORM);
        return sprites.containsKey(id) ? id : null;
    }

    Identifier gloves(Identifier sprite, boolean vox) {
        var id = equipmentLayer(sprite, vox ? VOX_GLOVES : GLOVES);
        return sprites.containsKey(id) ? id : null;
    }

    Identifier outerClothing(Identifier sprite, Identifier torso) {
        var variant = switch (torso.path()) {
            case "races/vox/torso" -> OUTER + "-vox";
            case "races/reptilian/torso" -> OUTER + "-reptilian";
            case "races/moth/torso" -> OUTER + "-moth";
            case "races/vulpkanin/torso" -> OUTER + "-vulpkanin";
            default -> OUTER;
        };
        var id = equipmentLayer(sprite, variant);
        if (sprites.containsKey(id)) return id;
        var base = equipmentLayer(sprite, OUTER);
        return sprites.containsKey(base) ? base : null;
    }

    Identifier headwear(Identifier sprite, Identifier head) {
        var state = HEAD;
        for (var species : HEAD_VARIANTS) {
            if (head.path().equals("races/" + species + "/head")) {
                state = HEAD + "-" + species;
                break;
            }
        }
        var id = equipmentLayer(sprite, state);
        return sprites.containsKey(id) ? id : null;
    }

    Identifier onFeet(Identifier sprite) {
        var id = equipmentLayer(sprite, FEET);
        return sprites.containsKey(id) ? id : null;
    }

    public java.util.List<Identifier> ids() {
        return sprites.keySet().stream().sorted(java.util.Comparator.comparing(Identifier::toString)).toList();
    }

    public java.util.Set<Cell> indexWalls(Iterable<Entity> entities) {
        neighbors.clear();
        for (var entity : entities) {
            var position = entity.get(TransformComponent.class);
            var sprite = BodySpriteSystem.renderedSprite(entity);
            if (position == null || sprite == null) continue;
            for (var layer : sprite.layers()) {
                var wall = walls.get(layer.sprite());
                if (wall != null) neighbors.put(Cell.at(position.x(), position.y()), wall);
            }
        }
        return neighbors.keySet();
    }

    WallSprites wall(Identifier id) { return walls.get(id); }

    Map<Cell, WallSprites> neighbors() { return neighbors; }

    public void draw(Batch batch, Identifier id, TransformComponent position, TextureRegion region,
                     float x, float y, float width, float height) {
        var wall = walls.get(id);
        if (wall == null) {
            batch.draw(region, x, y, width, height);
        } else {
            wall.draw(batch, neighbors, Cell.at(position.x(), position.y()), x, y, width, height);
        }
    }

    public boolean intersects(Entity entity, float left, float top, float right, float bottom) {
        var position = entity.get(TransformComponent.class);
        var sprite = BodySpriteSystem.renderedSprite(entity);
        if (position == null || sprite == null) return false;
        for (var layer : sprite.layers()) {
            var region = frame(layer.sprite(), position.direction());
            float w = region.getRegionWidth() / 2f;
            float h = region.getRegionHeight() / 2f;
            if (position.x() + w >= left && position.x() - w <= right
                    && position.y() + h >= top && position.y() - h <= bottom) return true;
        }
        return false;
    }

    boolean unshaded(Identifier id) { return sprites.get(id).unshaded(); }

    void advance(float delta) {
        animationTime += delta;
    }

    public TextureRegion frame(Identifier id, Direction direction) {
        return frame(id, direction, animationTime);
    }

    float duration(Identifier id) {
        var ends = sprites.get(id).ends();
        return ends == null ? 0 : ends[ends.length - 1];
    }

    TextureRegion frame(Identifier id, Direction direction, double time) {
        var sprite = sprites.get(id);
        if (sprite == null) throw new IllegalArgumentException("Unknown sprite: " + id);
        return sprite.frame(direction, time);
    }

    private static final class Rsi {
        private final String path;

        private final int width;

        private final int height;

        private final Map<String, Integer> directions = new HashMap<>();

        private final Map<String, float[]> frameEnds = new HashMap<>();

        private final HashSet<String> queued = new HashSet<>();

        Rsi(String path) {
            this.path = path;
            var meta = new JsonReader().parse(Gdx.files.classpath(path + "meta.json"));
            width = meta.get("size").getInt("x");
            height = meta.get("size").getInt("y");
            for (var state : meta.get("states")) {
                var name = state.getString("name");
                int count = state.getInt("directions", 1);
                directions.put(name, count);
                if (!state.has("delays")) continue;
                var ends = state.get("delays").get(0).asFloatArray();
                for (int i = 0; i < ends.length; i++) {
                    if (i > 0) ends[i] += ends[i - 1];
                }
                if (ends.length > 1 && ends[ends.length - 1] > 0) frameEnds.put(name, ends);
            }
        }

        void queueSpeciesLayer(AssetManager assets, String state, String species, String displacementState) {
            var variant = state + "-" + species;
            if (directions.containsKey(variant)) {
                queue(assets, variant);
                return;
            }
            directions.put(variant, 4);
            queued.add(variant);
            var source = new Pixmap(Gdx.files.classpath(path + state + ".png"));
            var map = new Pixmap(Gdx.files.classpath("assets/sprites/mobs/" + species + "/displacement.rsi/" + displacementState + ".png"));
            try {
                var result = new Pixmap(map.getWidth(), map.getHeight(), Pixmap.Format.RGBA8888);
                result.setBlending(Pixmap.Blending.None);
                int columns = source.getWidth() / width;
                int mapColumns = map.getWidth() / width;
                boolean single = directions.get(state) == 1;
                for (int y = 0; y < map.getHeight(); y++) {
                    for (int x = 0; x < map.getWidth(); x++) {
                        int displacement = map.getPixel(x, y);
                        int alpha = displacement & 255;
                        if (alpha == 0) continue;
                        int u = x % width + (displacement >>> 24) - 128;
                        int v = y % height + (displacement >>> 16 & 255) - 128;
                        if (u < 0 || u >= width || v < 0 || v >= height) continue;
                        int frame = single ? 0 : y / height * mapColumns + x / width;
                        int pixel = source.getPixel(frame % columns * width + u, frame / columns * height + v);
                        result.drawPixel(x, y, (pixel & 0xFFFFFF00) | (pixel & 255) * alpha / 255);
                    }
                }
                var params = new TextureParameter();
                params.textureData = new PixmapTextureData(result, result.getFormat(), false, true);
                assets.load(path + variant + ".png", Texture.class, params);
            } finally {
                source.dispose();
                map.dispose();
            }
        }

        void queue(AssetManager assets, String name) {
            int count = directions.getOrDefault(name, 0);
            if (count != 1 && count != 4) {
                throw new IllegalArgumentException("Expected one or four directions for " + path + name);
            }
            if (queued.add(name)) assets.load(path + name + ".png", Texture.class);
        }

        Sprite sprite(AssetManager assets, String name, boolean unshaded) {
            return new Sprite(frames(assets, name), frameEnds.get(name), unshaded);
        }

        TextureRegion[] frames(AssetManager assets, String name) {
            var texture = assets.get(path + name + ".png", Texture.class);
            int columns = texture.getWidth() / width;
            var ends = frameEnds.get(name);
            int count = directions.get(name) * (ends == null ? 1 : ends.length);
            if (columns * (texture.getHeight() / height) < count) {
                throw new IllegalArgumentException("Incomplete direction sheet: " + path + name);
            }
            var frames = new TextureRegion[count];
            for (int i = 0; i < frames.length; i++) {
                frames[i] = new TextureRegion(texture, i % columns * width, i / columns * height, width, height);
                frames[i].flip(false, true);
            }
            return frames;
        }
    }
}
