package frontierstories.common.prototypes;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.Strictness;
import frontierstories.common.Identifier;
import frontierstories.common.components.AmbientOcclusionComponent;
import frontierstories.common.components.BedComponent;
import frontierstories.common.components.GardenBedComponent;
import frontierstories.common.components.GrowthComponent;
import frontierstories.common.components.AppearanceComponent;
import frontierstories.common.components.BodyComponent;
import frontierstories.common.components.BodyPartComponent;
import frontierstories.common.components.CollisionComponent;
import frontierstories.common.components.DoorComponent;
import frontierstories.common.components.LightComponent;
import frontierstories.common.components.ShadowComponent;
import frontierstories.common.components.ComponentForm;
import frontierstories.common.components.NeedsComponent;
import frontierstories.common.components.GridPlacementComponent;
import frontierstories.common.components.EquipmentComponent;
import frontierstories.common.components.EquippableComponent;
import frontierstories.common.components.FactionComponent;
import frontierstories.common.components.InventoryComponent;
import frontierstories.common.components.ItemComponent;
import frontierstories.common.components.OpenOnPassageComponent;
import frontierstories.common.components.NpcSpawnPointComponent;
import frontierstories.common.components.PlayerSpawnPointComponent;
import frontierstories.common.components.PrioritiesComponent;
import frontierstories.common.components.RandomItemComponent;
import java.util.concurrent.ThreadLocalRandom;
import frontierstories.common.components.MarkingsComponent;
import frontierstories.common.components.MineableComponent;
import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.SpriteComponent;
import frontierstories.common.components.StatsComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.components.WanderingComponent;
import frontierstories.common.components.WorkComponent;
import frontierstories.common.config.MovementSettings;
import frontierstories.common.config.StatDefinition;
import frontierstories.common.ecs.Entity;
import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.prototypes.EntityPrototype.ComponentFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class PrototypeRegistry {
    private static final String ROOT = "/data/prototypes/";

    private static final Gson JSON = new GsonBuilder().setStrictness(Strictness.STRICT).create();

    private final Map<Identifier, EntityPrototype> prototypes = new HashMap<>();

    public record FactionPrototype(Identifier id, String name, Map<Identifier, Integer> relations) {
        public static final Identifier PLAYER = Identifier.parse("frontierstories:player");

        public FactionPrototype {
            relations = Map.copyOf(relations);
        }

        public int relationTo(Identifier target) {
            return relations.getOrDefault(target, 0);
        }
    }

    private final Map<Identifier, FactionPrototype> factions = new HashMap<>();

    public List<Identifier> factionIds() {
        return factions.keySet().stream().sorted(java.util.Comparator.comparing(Identifier::toString)).toList();
    }

    public FactionPrototype faction(Identifier id) {
        var faction = factions.get(id);
        if (faction == null) throw new IllegalArgumentException("Unknown faction: " + id);
        return faction;
    }

    public record TilePrototype(Identifier id, String sprite, String edges) { }

    private final Map<Identifier, TilePrototype> tiles = new HashMap<>();

    public List<TilePrototype> tiles() {
        return tiles.values().stream().sorted(java.util.Comparator.comparing(tile -> tile.id().toString())).toList();
    }

    private final Map<Identifier, BodyPartComponent> bodyParts = new HashMap<>();

    private final List<Identifier> items = new ArrayList<>();

    private final List<Identifier> mobs = new ArrayList<>();

    public List<Identifier> mobIds() { return List.copyOf(mobs); }

    public List<Identifier> itemIds() { return List.copyOf(items); }

    private PrototypeRegistry() { }

    public static PrototypeRegistry load() {
        var registry = new PrototypeRegistry();
        try (var index = reader("index.txt")) {
            var definitions = new ArrayList<Definition>();
            for (var file : index.lines().filter(file -> !file.isBlank()).toList()) {
                registry.loadFile(file, definitions);
            }
            for (var faction : registry.factions.values()) {
                for (var target : faction.relations().keySet()) registry.faction(target);
            }
            // Resolve body references only after all part slots have been indexed.
            for (var definition : definitions) registry.register(definition);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read prototype index", e);
        }
        return registry;
    }

    public List<Identifier> bodyParts(BodyComponent.Slot slot) {
        return bodyParts.keySet().stream().filter(id -> bodyParts.get(id).slot() == slot)
            .sorted(java.util.Comparator.comparing(Identifier::toString)).toList();
    }

    public BodyComponent.Slot bodySlot(Identifier id) {
        var part = bodyParts.get(id);
        if (part == null) throw new IllegalArgumentException("Unknown body part: " + id);
        return part.slot();
    }

    public List<Identifier> entityIds() {
        return prototypes.keySet().stream().sorted(java.util.Comparator.comparing(Identifier::toString)).toList();
    }

    public void resolveRandomItems(EntityRegistry entities) {
        var pending = new ArrayList<Entity>();
        for (var entity : entities.entities()) {
            if (entity.get(RandomItemComponent.class) != null) pending.add(entity);
        }
        for (var entity : pending) resolveItem(entity, entities);
    }

    public Entity spawn(Identifier id, EntityRegistry entities, float x, float y) {
        var entity = instantiate(id, entities, x, y);
        return resolveItem(entity, entities);
    }

    public Entity resolveItem(Entity entity, EntityRegistry entities) {
        var random = entity.get(RandomItemComponent.class);
        var position = entity.get(TransformComponent.class);
        if (random == null || position == null) return entity;
        var rng = ThreadLocalRandom.current();
        if (random.items().isEmpty() || rng.nextDouble(100) >= random.spawnChance()) {
            entities.removeEntity(entity);
            return null;
        }
        var id = random.choose(rng);
        if (!items.contains(id)) return entity;
        var item = instantiate(id, entities, position.x(), position.y());
        entities.removeEntity(entity);
        return item;
    }

    public Entity restore(Identifier id, EntityRegistry entities) {
        var prototype = prototypes.get(id);
        return prototype == null ? entities.createEntity(id) : prototype.spawn(entities, 0, 0);
    }

    public Entity instantiate(Identifier id, EntityRegistry entities, float x, float y) {
        var prototype = prototypes.get(id);
        if (prototype == null) throw new IllegalArgumentException("Unknown entity prototype: " + id);
        return prototype.spawn(entities, x, y);
    }

    private static BufferedReader reader(String file) {
        var input = PrototypeRegistry.class.getResourceAsStream(ROOT + file);
        if (input == null) throw new IllegalArgumentException("Missing resource: " + ROOT + file);
        return new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
    }

    private record Definition(String file, Identifier id, JsonObject components) { }

    private void loadFile(String file, List<Definition> definitions) {
        try (var reader = reader(file)) {
            var data = JSON.fromJson(reader, JsonElement.class);
            if (data == null) throw new IllegalArgumentException("Empty prototype file");
            if (file.startsWith("factions/")) {
                for (var item : data.getAsJsonArray()) {
                    var dataItem = item.getAsJsonObject();
                    var id = Identifier.parse(requiredString(dataItem, "id"));
                    var relations = new HashMap<Identifier, Integer>();
                    if (dataItem.has("relations")) {
                        for (var entry : dataItem.getAsJsonObject("relations").entrySet()) {
                            var target = Identifier.parse(entry.getKey());
                            var value = entry.getValue().getAsJsonPrimitive();
                            if (!value.isNumber()) throw new IllegalArgumentException("Expected numeric relation: " + id + " -> " + target);
                            int score = value.getAsBigDecimal().intValueExact();
                            if (score < -100 || score > 100) {
                                throw new IllegalArgumentException("Relation outside [-100, 100]: " + id + " -> " + target);
                            }
                            relations.put(target, score);
                        }
                    }
                    var definition = new FactionPrototype(id, requiredString(dataItem, "name"), relations);
                    if (factions.putIfAbsent(id, definition) != null) {
                        throw new IllegalArgumentException("Duplicate faction: " + id);
                    }
                }
            } else if (file.startsWith("tiles/")) {
                for (var item : data.getAsJsonArray()) {
                    var tile = item.getAsJsonObject();
                    var id = Identifier.parse(requiredString(tile, "id"));
                    var definition = new TilePrototype(id, requiredString(tile, "sprite"),
                        tile.has("edges") ? requiredString(tile, "edges") : null);
                    if (tiles.putIfAbsent(id, definition) != null) throw new IllegalArgumentException("Duplicate tile: " + id);
                }
            } else if (data.isJsonArray()) {
                for (var item : data.getAsJsonArray()) definitions.add(readDefinition(file, item.getAsJsonObject()));
            } else {
                definitions.add(readDefinition(file, data.getAsJsonObject()));
            }
        } catch (IOException | RuntimeException e) {
            throw new IllegalArgumentException("Cannot load " + ROOT + file + ": " + e.getMessage(), e);
        }
    }

    private Definition readDefinition(String file, JsonObject data) {
        var id = Identifier.parse(requiredString(data, "id"));
        if (!data.has("components") || !data.get("components").isJsonObject()) {
            throw new IllegalArgumentException("Expected a components object for " + id);
        }
        var components = data.getAsJsonObject("components");
        if (file.startsWith("mobs/")) mobs.add(id);
        if (components.has("item") && !components.has("randomItem")) items.add(id);
        if (components.has("bodyPart")) {
            var slot = BodyComponent.Slot.parse(requiredString(components.getAsJsonObject("bodyPart"), "slot"));
            if (bodyParts.putIfAbsent(id, new BodyPartComponent(slot)) != null) {
                throw new IllegalArgumentException("Duplicate body part: " + id);
            }
        }
        return new Definition(file, id, components);
    }

    private void register(Definition definition) {
        var id = definition.id();
        try {
            var components = new ArrayList<ComponentFactory>();
            for (var entry : definition.components().entrySet()) {
                if (!entry.getValue().isJsonObject()) {
                    throw new IllegalArgumentException("Expected an object for " + entry.getKey());
                }
                components.add(component(id, entry.getKey(), entry.getValue().getAsJsonObject()));
            }
            if (components.isEmpty()) throw new IllegalArgumentException("Empty prototype: " + id);
            if (prototypes.putIfAbsent(id, new EntityPrototype(id, components)) != null) {
                throw new IllegalArgumentException("Duplicate prototype: " + id);
            }
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Cannot load " + id + " from " + definition.file() + ": " + e.getMessage(), e);
        }
    }

    private static int grams(JsonObject data, String field) {
        var value = data.get(field);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Expected grams for " + field);
        }
        return value.getAsBigDecimal().intValueExact();
    }

    private ComponentFactory component(Identifier prototypeId, String type, JsonObject data) {
        return switch (type) {
            case "gridPlacement" -> (x, y) -> new GridPlacementComponent();
            case "faction" -> {
                var faction = faction(Identifier.parse(requiredString(data, "faction")));
                yield (x, y) -> new FactionComponent(faction.id());
            }
            case "npcSpawnPoint" -> {
                var faction = faction(Identifier.parse(requiredString(data, "faction")));
                var residents = new ArrayList<NpcSpawnPointComponent.Resident>();
                for (var entry : data.getAsJsonObject("residents").entrySet()) {
                    var id = Identifier.parse(entry.getKey());
                    if (!mobs.contains(id)) throw new IllegalArgumentException("Unknown NPC prototype: " + id);
                    var count = entry.getValue().getAsJsonPrimitive();
                    if (!count.isNumber()) throw new IllegalArgumentException("Expected NPC count for " + id);
                    residents.add(new NpcSpawnPointComponent.Resident(id, count.getAsBigDecimal().intValueExact()));
                }
                var marker = new NpcSpawnPointComponent(faction.id(), residents);
                yield (x, y) -> marker;
            }
            case "playerSpawnPoint" -> {
                var scenario = requiredString(data, "scenario");
                yield (x, y) -> new PlayerSpawnPointComponent(scenario);
            }
            case "door" -> {
                var opening = Identifier.parse(requiredString(data, "openingSprite"));
                var open = Identifier.parse(requiredString(data, "openSprite"));
                var closing = Identifier.parse(requiredString(data, "closingSprite"));
                yield (x, y) -> new DoorComponent(opening, open, closing);
            }
            case "openOnPassage" -> {
                var openSprite = Identifier.parse(requiredString(data, "openSprite"));
                yield (x, y) -> new OpenOnPassageComponent(openSprite);
            }
            case "mineable" -> (x, y) -> new MineableComponent();
            case "ambientOcclusion" -> (x, y) -> new AmbientOcclusionComponent();
            case "bed" -> (x, y) -> new BedComponent();
            case "growth" -> {
                var stages = new ArrayList<Identifier>();
                for (var stage : data.getAsJsonArray("stages")) stages.add(Identifier.parse(stage.getAsString()));
                var item = Identifier.parse(requiredString(data, "harvestItem"));
                if (!items.contains(item)) throw new IllegalArgumentException("Unknown item: " + item);
                var blacklist = new ArrayList<String>();
                for (var bedType : data.getAsJsonArray("blacklist")) blacklist.add(bedType.getAsString().strip());
                var growth = new GrowthComponent(stages, data.get("secondsPerStage").getAsFloat(),
                    Identifier.parse(requiredString(data, "harvestSprite")), item,
                    data.get("harvestCount").getAsBigDecimal().intValueExact(), blacklist);
                yield (x, y) -> growth;
            }
            case "gardenBed" -> {
                var bed = JSON.fromJson(data, GardenBedComponent.class);
                yield (x, y) -> bed;
            }
            case "shadow" -> {
                var shadow = JSON.fromJson(data, ShadowComponent.class);
                yield (x, y) -> shadow;
            }
            case "light" -> {
                var light = JSON.fromJson(data, LightComponent.class);
                yield (x, y) -> light;
            }
            case "collision" -> {
                var collision = JSON.fromJson(data, CollisionComponent.class);
                yield (x, y) -> collision;
            }
            case "bodyPart" -> {
                var part = bodyParts.get(prototypeId);
                yield (x, y) -> part;
            }
            case "wandering" -> (x, y) -> new WanderingComponent();
            case "work" -> {
                var work = JSON.fromJson(data, WorkComponent.class);
                yield (x, y) -> work;
            }
            case "priorities" -> {
                var priorities = JSON.fromJson(data, PrioritiesComponent.class);
                yield (x, y) -> priorities;
            }
            case "equipment" -> {
                var feet = data.has("feet") ? Identifier.parse(requiredString(data, "feet")) : null;
                if (feet != null && !items.contains(feet)) throw new IllegalArgumentException("Unknown footwear: " + feet);
                var uniform = data.has("uniform") ? Identifier.parse(requiredString(data, "uniform")) : null;
                if (uniform != null && !items.contains(uniform)) throw new IllegalArgumentException("Unknown uniform: " + uniform);
                var gloves = data.has("gloves") ? Identifier.parse(requiredString(data, "gloves")) : null;
                if (gloves != null && !items.contains(gloves)) throw new IllegalArgumentException("Unknown gloves: " + gloves);
                var head = data.has("head") ? Identifier.parse(requiredString(data, "head")) : null;
                if (head != null && !items.contains(head)) throw new IllegalArgumentException("Unknown headwear: " + head);
                var outer = data.has("outerClothing") ? Identifier.parse(requiredString(data, "outerClothing")) : null;
                if (outer != null && !items.contains(outer)) throw new IllegalArgumentException("Unknown outer clothing: " + outer);
                yield (x, y) -> new EquipmentComponent(null,
                    feet == null ? null : instantiate(feet, new EntityRegistry(), x, y),
                    uniform == null ? null : instantiate(uniform, new EntityRegistry(), x, y),
                    gloves == null ? null : instantiate(gloves, new EntityRegistry(), x, y),
                    head == null ? null : instantiate(head, new EntityRegistry(), x, y),
                    outer == null ? null : instantiate(outer, new EntityRegistry(), x, y));
            }
            case "equippable" -> {
                var slot = EquipmentComponent.Slot.valueOf(requiredString(data, "slot").toUpperCase(Locale.ROOT));
                yield (x, y) -> new EquippableComponent(slot);
            }
            case "inventory" -> {
                var inventory = new InventoryComponent(grams(data, "capacityGrams"), List.of());
                yield (x, y) -> inventory;
            }
            case "randomItem" -> {
                var choices = new ArrayList<RandomItemComponent.Choice>();
                if (data.has("items")) {
                    for (var entry : data.getAsJsonObject("items").entrySet()) {
                        var id = Identifier.parse(entry.getKey());
                        if (!items.contains(id)) throw new IllegalArgumentException("Unknown item: " + id);
                        choices.add(new RandomItemComponent.Choice(id, entry.getValue().getAsFloat()));
                    }
                }
                var random = new RandomItemComponent(choices, data.has("spawnChance") ? data.get("spawnChance").getAsFloat() : 100f);
                yield (x, y) -> random;
            }
            case "item" -> {
                var item = new ItemComponent(requiredString(data, "name"), grams(data, "weightGrams"));
                yield (x, y) -> item;
            }
            case "needs" -> {
                var needs = JSON.fromJson(data, NeedsComponent.class);
                yield (x, y) -> needs;
            }
            case "stats" -> {
                if (!data.has("groundSpeedLevel")) data.addProperty("groundSpeedLevel", StatDefinition.GROUND.initialLevel());
                if (!data.has("spaceSpeedLevel")) data.addProperty("spaceSpeedLevel", StatDefinition.SPACE.initialLevel());
                var stats = JSON.fromJson(data, StatsComponent.class);
                yield (x, y) -> stats;
            }
            case "movement" -> {
                var movement = new MovementComponent(movementSpeed(data, "groundSpeed", MovementSettings.GROUND),
                    movementSpeed(data, "spaceSpeed", MovementSettings.SPACE));
                yield (x, y) -> movement;
            }
            case "transform" -> {
                var direction = TransformComponent.Direction.valueOf(
                    requiredString(data, "direction").toUpperCase(Locale.ROOT));
                yield (x, y) -> new TransformComponent(x, y, direction);
            }
            case "sprite" -> {
                if (!data.has("layers") || !data.get("layers").isJsonArray()) {
                    throw new IllegalArgumentException("Expected an array for sprite.layers");
                }
                var layers = new ArrayList<SpriteComponent.Layer>();
                for (var value : data.getAsJsonArray("layers")) {
                    if (value.isJsonObject()) {
                        var layer = value.getAsJsonObject();
                        var sprite = Identifier.parse(requiredString(layer, "sprite"));
                        int rgb = ComponentForm.parseColor(requiredString(layer, "rgb"));
                        layers.add(new SpriteComponent.Layer(sprite, rgb));
                        continue;
                    }
                    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
                        throw new IllegalArgumentException("Expected a sprite ID in sprite.layers");
                    }
                    layers.add(new SpriteComponent.Layer(Identifier.parse(value.getAsString())));
                }
                var sprite = new SpriteComponent(layers);
                yield (x, y) -> sprite;
            }
            case "body" -> {
                if (!data.has("parts") || !data.get("parts").isJsonObject()) {
                    throw new IllegalArgumentException("Expected an object for body.parts");
                }
                var parts = new EnumMap<BodyComponent.Slot, Identifier>(BodyComponent.Slot.class);
                var assignments = data.getAsJsonObject("parts");
                for (var key : assignments.keySet()) {
                    var slot = BodyComponent.Slot.parse(key);
                    if (assignments.get(key).isJsonNull()) continue;
                    var id = Identifier.parse(requiredString(assignments, key));
                    parts.put(slot, id);
                }
                var body = BodyComponent.validated(parts, this);
                yield (x, y) -> body;
            }
            case "markings" -> {
                var marks = new EnumMap<MarkingsComponent.Slot, MarkingsComponent.Mark>(MarkingsComponent.Slot.class);
                for (var entry : data.entrySet()) {
                    var slot = MarkingsComponent.Slot.valueOf(entry.getKey().toUpperCase(Locale.ROOT));
                    var mark = entry.getValue().getAsJsonObject();
                    Integer color = mark.has("rgb") ? ComponentForm.parseColor(requiredString(mark, "rgb")) : null;
                    marks.put(slot, new MarkingsComponent.Mark(requiredString(mark, "style"), color));
                }
                var markings = new MarkingsComponent(marks);
                yield (x, y) -> markings;
            }
            case "appearance" -> {
                var body = AppearanceComponent.BodyType.valueOf(
                    requiredString(data, "bodyType").toUpperCase(Locale.ROOT));
                var color = requiredString(data, "skinColor");
                int rgb = ComponentForm.parseColor(color);
                yield (x, y) -> new AppearanceComponent(body, rgb);
            }
            default -> throw new IllegalArgumentException("Unknown component: " + type);
        };
    }

    private static float movementSpeed(JsonObject data, String key, MovementSettings settings) {
        if (!data.has(key)) return settings.baseSpeed();
        var value = data.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Expected a numeric movement." + key);
        }
        return value.getAsFloat();
    }

    private static String requiredString(JsonObject data, String field) {
        var value = data.get(field);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()
                || value.getAsString().isBlank()) {
            throw new IllegalArgumentException("Expected a non-empty string for " + field);
        }
        return value.getAsString().strip();
    }
}
