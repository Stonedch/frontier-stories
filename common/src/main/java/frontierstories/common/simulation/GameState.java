package frontierstories.common.simulation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializer;
import com.google.gson.stream.JsonReader;
import frontierstories.common.BuildInfo;
import frontierstories.common.Identifier;
import frontierstories.common.components.ComponentType;
import frontierstories.common.components.GridPlacementComponent;
import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.NeedsComponent;
import frontierstories.common.components.PrioritiesComponent;
import frontierstories.common.components.SquadComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.components.WorkComponent;
import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;
import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.prototypes.PrototypeRegistry;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class GameState {
    private static final Gson JSON = new GsonBuilder()
        .registerTypeAdapter(Entity.class, (JsonSerializer<Entity>) (entity, type, context) -> captureEntity(entity))
        .create();

    private static final EntityReader COPIER = new EntityReader(null);

    private static final List<Class<? extends Component>> TYPES = new ArrayList<>();

    static {
        for (var type : ComponentType.TYPES) TYPES.add(type.type());
        TYPES.add(SquadRoster.RosterPosition.class);
    }

    public record View(float x, float y, float zoom) { }

    private record Snapshot(String buildNumber, UUID player, double elapsed, float speed, float resumeSpeed,
                            View view, List<SquadComponent> squads, List<JsonObject> entities, List<TileMap.Tile> tiles,
                            int generatedLimit, String factionName) { }

    public String factionName;

    private int generatedLimit = WorldBounds.CELL_LIMIT;

    public final EntityRegistry entities = new EntityRegistry();

    public final TileMap tiles = new TileMap();

    public final GameClock clock = new GameClock();

    public final SquadRoster roster;

    public final View initialView;

    public GameState() {
        this(UUID.randomUUID(), null);
    }

    public GameState(Scenario scenario, PrototypeRegistry prototypes, float zoom) {
        roster = new SquadRoster(entities, UUID.randomUUID());
        if (!scenario.skipWorldGeneration()) WorldGenerator.generate(this, prototypes, 0, scenario.units());
        var point = scenario.start(prototypes, this);
        Scenario.spawnResidents(prototypes, this);
        initialView = point == null ? null : new View(point.x(), point.y(), zoom);
    }

    private GameState(UUID player, View view) {
        roster = new SquadRoster(entities, player);
        initialView = view;
    }

    static List<JsonObject> captureEntities(EntityRegistry entities) {
        var rows = new ArrayList<JsonObject>();
        for (var entity : entities.entities()) rows.add(captureEntity(entity));
        return List.copyOf(rows);
    }

    public static Entity duplicate(Entity source, EntityRegistry destination, float x, float y) {
        var position = source.get(TransformComponent.class);
        if (position == null) throw new IllegalArgumentException("Cannot place an entity without a transform");
        var copy = COPIER.read(destination, captureEntity(source));
        copy.add(GridPlacementComponent.place(copy, new TransformComponent(x, y, position.direction())));
        var movement = copy.get(MovementComponent.class);
        if (movement != null) copy.add(new MovementComponent(movement.groundSpeed(), movement.spaceSpeed()));
        copy.remove(SquadRoster.RosterPosition.class);
        return copy;
    }

    private static JsonObject captureEntity(Entity entity) {
        var row = new JsonObject();
        if (entity.prototypeId() != null) row.addProperty("prototypeId", entity.prototypeId().toString());
        for (var type : TYPES) {
            var component = entity.get(type);
            if (component != null) row.add(type.getSimpleName(), JSON.toJsonTree(component));
        }
        return row;
    }

    public void save(Path file, View view) throws IOException {
        var rows = captureEntities(entities);
        var snapshot = new Snapshot(BuildInfo.BUILD_NUMBER, roster.playerId(), clock.elapsedSeconds(), clock.persistentSpeed(),
            clock.persistentResumeSpeed(), view, roster.squads(), rows, List.copyOf(tiles.tiles()), generatedLimit, factionName);
        Path directory = Files.createDirectories(file.toAbsolutePath().getParent());
        Path temp = Files.createTempFile(directory, "save-", ".tmp");
        try {
            Files.writeString(temp, JSON.toJson(snapshot));
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public static String savedBuildNumber(Path file) throws IOException {
        try (var reader = new JsonReader(Files.newBufferedReader(file))) {
            reader.beginObject();
            while (reader.hasNext()) {
                if (reader.nextName().equals("buildNumber")) return reader.nextString();
                reader.skipValue();
            }
            return null;
        }
    }

    public static final class BuildMismatchException extends IOException {
        public final String savedBuild;

        private BuildMismatchException(String savedBuild) {
            super("Save build: " + savedBuild + ", current build: " + BuildInfo.BUILD_NUMBER);
            this.savedBuild = savedBuild;
        }
    }

    public static GameState load(Path file) throws IOException {
        var snapshot = JSON.fromJson(Files.readString(file), Snapshot.class);
        if (snapshot != null && !BuildInfo.BUILD_NUMBER.equals(snapshot.buildNumber)) {
            throw new BuildMismatchException(snapshot.buildNumber);
        }
        if (snapshot == null || snapshot.player == null || snapshot.squads.isEmpty()
                || snapshot.view.zoom <= 0) {
            throw new IOException("Invalid or unsupported save");
        }
        var state = new GameState(snapshot.player, snapshot.view);
        state.clock.restore(snapshot.elapsed);
        var prototypes = PrototypeRegistry.load();
        restoreEntities(state.entities, snapshot.entities, prototypes);
        state.roster.restore(snapshot.squads);
        state.factionName = snapshot.factionName;
        if (snapshot.tiles != null) {
            for (var tile : snapshot.tiles) state.tiles.put(tile.cell(), tile.id());
        }
        if (snapshot.generatedLimit > 0 && snapshot.generatedLimit < WorldBounds.CELL_LIMIT) {
            WorldGenerator.generate(state, prototypes, snapshot.generatedLimit);
            Scenario.spawnResidents(prototypes, state);
        }
        state.generatedLimit = Math.max(state.generatedLimit, snapshot.generatedLimit);
        return state;
    }

    static void restoreEntities(EntityRegistry entities, List<JsonObject> rows, PrototypeRegistry prototypes) {
        if (rows.isEmpty()) return;
        var reader = new EntityReader(prototypes);
        for (var row : rows) reader.read(entities, row);
    }

    private static final class EntityReader {
        private final PrototypeRegistry prototypes;

        private final Gson json = new GsonBuilder()
            .registerTypeAdapter(Entity.class, (JsonDeserializer<Entity>) (value, type, context) ->
                read(new EntityRegistry(), value.getAsJsonObject()))
            .create();

        private EntityReader(PrototypeRegistry prototypes) {
            this.prototypes = prototypes;
        }

        private Entity read(EntityRegistry entities, JsonObject row) {
            var movement = row.getAsJsonObject(MovementComponent.class.getSimpleName());
            if (movement != null && movement.has("speed")) {
                var speed = movement.remove("speed");
                movement.add("groundSpeed", speed);
                movement.add("spaceSpeed", speed);
            }
            // Older inventory entries stored the raw component map keyed by Class.toString().
            var legacy = row.getAsJsonObject("components");
            var id = row.has("prototypeId") ? Identifier.parse(row.get("prototypeId").getAsString()) : null;
            // Saved components override defaults. Exact duplicates skip prototype expansion.
            var entity = id == null || prototypes == null ? entities.createEntity(id) : prototypes.restore(id, entities);
            if (row.has("FatigueComponent") && !row.has("NeedsComponent")) {
                double fatigue = row.getAsJsonObject("FatigueComponent").get("value").getAsDouble();
                entity.add(new NeedsComponent(Map.of("fatigue", fatigue)));
            }
            var priorities = row.getAsJsonObject(PrioritiesComponent.class.getSimpleName());
            if (priorities != null && priorities.has("workEnabled") && !row.has(WorkComponent.class.getSimpleName())) {
                entity.add(new WorkComponent(priorities.get("workEnabled").getAsBoolean()));
            }
            for (var type : TYPES) {
                var value = legacy == null ? row.get(type.getSimpleName()) : legacy.get(type.toString());
                if (value != null) entity.add(json.fromJson(value, type));
            }
            return entity;
        }
    }
}
