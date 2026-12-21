package frontierstories.client.presentation.systems;

import com.badlogic.gdx.graphics.OrthographicCamera;
import frontierstories.common.components.LightComponent;
import frontierstories.common.components.ShadowComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.simulation.TileMap;
import frontierstories.common.simulation.TileMap.Cell;
import frontierstories.common.simulation.TileMap.Chunk;
import frontierstories.common.simulation.TileMap.Tile;
import frontierstories.common.simulation.WorldBounds;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class RenderChunks {
    private final EntityRegistry registry;

    private final int padding;

    private final Map<Chunk, Set<Entity>> chunks = new HashMap<>();

    private final Map<Entity, Chunk> locations = new HashMap<>();

    private final Map<Entity, Long> order = new HashMap<>();

    private final Map<Entity, Float> reach = new HashMap<>();

    private final List<Entity> active = new ArrayList<>();

    private final List<Entity> visible = new ArrayList<>();

    private final List<Tile> activeTiles = new ArrayList<>();

    private final List<Tile> visibleTiles = new ArrayList<>();

    private Chunk first;

    private Chunk last;

    private long nextOrder;

    private long revision = -1;

    private boolean moved;

    private boolean changed;

    private boolean tilesChanged;

    private boolean rangeChanged = true;

    private int margin;

    private float left;

    private float right;

    private float top;

    private float bottom;

    RenderChunks(EntityRegistry registry, int maxSpriteSize) {
        this.registry = registry;
        padding = Math.max(1, Math.ceilDiv(maxSpriteSize, 2 * TileMap.SIZE));
        for (var entity : registry.entities()) index(entity);
        registry.onChange(this::index);
    }

    private void index(Entity entity) {
        var previous = locations.get(entity);
        var position = entity.get(TransformComponent.class);
        Chunk current = null;
        if (registry.contains(entity)) {
            order.computeIfAbsent(entity, key -> nextOrder++);
            if (position != null) current = Cell.at(position.x(), position.y()).chunk();
        } else {
            order.remove(entity);
        }
        var light = entity.get(LightComponent.class);
        var shadow = entity.get(ShadowComponent.class);
        if (current != null && (light != null || shadow != null)) {
            float radius = light == null ? 0 : light.radius();
            if (shadow != null) radius = Math.max(radius, shadow.width() + shadow.length() + Math.abs(shadow.offsetY()));
            if (!Objects.equals(reach.put(entity, radius), radius)) rangeChanged = true;
        } else {
            if (reach.remove(entity) != null) rangeChanged = true;
        }
        boolean nearby = active(previous) || active(current);
        changed |= nearby;
        if (Objects.equals(previous, current)) return;
        if (previous != null) {
            var members = chunks.get(previous);
            members.remove(entity);
            if (members.isEmpty()) chunks.remove(previous);
            locations.remove(entity);
        }
        if (current != null) {
            chunks.computeIfAbsent(current, key -> new HashSet<>()).add(entity);
            locations.put(entity, current);
        }
        moved |= nearby;
    }

    private boolean active(Chunk chunk) {
        return chunk != null && first != null && chunk.x() >= first.x() - margin && chunk.x() <= last.x() + margin
            && chunk.y() >= first.y() - margin && chunk.y() <= last.y() + margin;
    }

    boolean update(OrthographicCamera camera, TileMap map) {
        float width = camera.viewportWidth * camera.zoom / 2;
        float height = camera.viewportHeight * camera.zoom / 2;
        left = camera.position.x - width;
        right = camera.position.x + width;
        top = camera.position.y - height;
        bottom = camera.position.y + height;
        var min = Cell.at(left, top).offset(-padding, -padding).chunk();
        var max = Cell.at(right, bottom).offset(padding, padding).chunk();
        int previousMargin = margin;
        if (rangeChanged) {
            float range = LightingSystem.RANGE * TileMap.SIZE;
            for (float radius : reach.values()) range = Math.max(range, radius);
            int cells = Math.min(WorldBounds.CELL_LIMIT * 2, (int) Math.ceil(range / TileMap.SIZE));
            margin = Math.ceilDiv(cells + 1, WorldBounds.CHUNK_SIZE);
            rangeChanged = false;
        }
        boolean shifted = previousMargin != margin || !min.equals(first) || !max.equals(last);
        tilesChanged = shifted || revision != map.revision();
        boolean entitiesChanged = shifted || moved;
        if (tilesChanged || entitiesChanged) {
            first = min;
            last = max;
            revision = map.revision();
            collect(map, tilesChanged, entitiesChanged);
            moved = false;
        }
        boolean refresh = changed || tilesChanged;
        changed = false;
        return refresh;
    }

    private void collect(TileMap map, boolean tilesChanged, boolean entitiesChanged) {
        if (tilesChanged) {
            activeTiles.clear();
            visibleTiles.clear();
        }
        if (entitiesChanged) {
            active.clear();
            visible.clear();
        }
        int limit = WorldBounds.CELL_LIMIT / WorldBounds.CHUNK_SIZE;
        for (int y = Math.max(-limit - 1, first.y() - margin); y <= Math.min(limit, last.y() + margin); y++) {
            for (int x = Math.max(-limit - 1, first.x() - margin); x <= Math.min(limit, last.x() + margin); x++) {
                var chunk = new Chunk(x, y);
                boolean inside = x >= first.x() && x <= last.x() && y >= first.y() && y <= last.y();
                if (tilesChanged) {
                    var tiles = map.tiles(chunk);
                    activeTiles.addAll(tiles);
                    if (inside) visibleTiles.addAll(tiles);
                }
                if (entitiesChanged) {
                    var members = chunks.get(chunk);
                    if (members == null) continue;
                    active.addAll(members);
                    if (inside) visible.addAll(members);
                }
            }
        }
        if (entitiesChanged) {
            visible.sort(Comparator.comparingLong(order::get));
            active.sort(Comparator.comparingLong(order::get));
        }
    }

    public boolean intersects(float x, float y, float width, float height) {
        return x + width >= left && x <= right && y + height >= top && y <= bottom;
    }

    public Iterable<Entity> visible() { return visible; }

    public Iterable<Entity> active() { return active; }

    Iterable<Tile> visibleTiles() { return visibleTiles; }

    Iterable<Tile> activeTiles() { return activeTiles; }

    boolean tilesChanged() { return tilesChanged; }

    void dispose() { registry.onChange(null); }
}
