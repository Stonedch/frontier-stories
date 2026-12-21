package frontierstories.client.presentation.systems;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Vector2;
import frontierstories.client.config.PostProcessingSettings;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.PresentationSystem;
import frontierstories.client.presentation.systems.sprites.SpriteRegistry;
import frontierstories.common.components.AmbientOcclusionComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.TileMap;
import frontierstories.common.simulation.TileMap.Cell;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class LightingSystem extends PresentationSystem {
    static final int RANGE = 8;

    static final int STEPS = 12;

    public static final int BLOCKS = 8;

    static final int BLOCK = TileMap.SIZE / BLOCKS;

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final TileMap map;

    private final SpriteRegistry sprites;

    private final PostProcessingSettings effects;

    private final Map<Cell, float[]> occlusion = new HashMap<>();

    private final Color[] palette = new Color[STEPS + 1];

    private final Map<Cell, Color[]> blocks = new HashMap<>();

    private final LocalLighting local = new LocalLighting();

    private Set<Cell> walls = Set.of();

    private Set<Cell> occluders = Set.of();

    private final Set<Cell> currentOccluders = new HashSet<>();

    private final RenderChunks chunks;

    public RenderChunks chunks() { return chunks; }

    public LightingSystem(PresentationContext context, TileMap map, SpriteRegistry sprites, PostProcessingSettings effects) {
        super(context);
        this.effects = effects;
        this.map = map;
        chunks = new RenderChunks(context.entityRegistry(), sprites.maxSpriteSize());
        this.sprites = sprites;
        var ambient = new Color(0.08f, 0.09f, 0.12f, 1);
        var spaceLight = new Color(0.23f, 0.39f, 0.68f, 1);
        for (int i = 0; i <= STEPS; i++) {
            palette[i] = ambient.cpy().lerp(spaceLight, (float) i / STEPS);
        }
    }

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        if (!chunks.update((OrthographicCamera) context().viewport().getCamera(), map)) return;
        var current = sprites.indexWalls(chunks.active());
        currentOccluders.clear();
        for (var entity : chunks.active()) {
            if (entity.get(AmbientOcclusionComponent.class) == null) continue;
            var position = entity.get(TransformComponent.class);
            if (position != null) currentOccluders.add(Cell.at(position.x(), position.y()));
        }
        boolean changed = chunks.tilesChanged() || !walls.equals(current) || !occluders.equals(currentOccluders);
        if (changed) rebuild(current);
        local.update(chunks.active(), walls, blocks, changed);
    }

    private void rebuild(Set<Cell> current) {
        walls = new HashSet<>(current);
        occluders = new HashSet<>(currentOccluders);
        var levels = calculate(map, walls, chunks.activeTiles());
        blocks.clear();
        occlusion.clear();
        for (var tile : chunks.activeTiles()) {
            if (!walls.contains(tile.cell())) cache(tile.cell(), levels);
        }
        for (var wall : walls) {
            var faces = wallFaces(wall, map, walls, levels);
            var colors = new Color[BLOCKS * BLOCKS];
            for (int i = 0; i < colors.length; i++) {
                colors[i] = palette[wallShade(faces, i % BLOCKS, i / BLOCKS)];
            }
            store(wall, colors);
        }
        // Edge strips and corner sprites occupy the adjacent empty cells.
        // Include them only in the rendering grid, after space light propagation.
        var exposed = new Color[]{palette[STEPS]};
        for (var tile : chunks.activeTiles()) {
            if (sprites.tile(tile.id()) == null || sprites.tile(tile.id()).edge(0) == null) continue;
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    blocks.putIfAbsent(tile.cell().offset(dx, dy), exposed);
                }
            }
        }
    }

    static float[] wallFaces(Cell wall, TileMap map, Set<Cell> walls, Map<Cell, Float> levels) {
        float[] faces = new float[SIDES.length + 4];
        for (int i = 0; i < SIDES.length; i++) {
            var neighbor = wall.offset(SIDES[i][0], SIDES[i][1]);
            if (walls.contains(neighbor)) continue;
            faces[i] = map.get(neighbor) == null ? 1f : levels.getOrDefault(neighbor, 0f);
        }

        for (int i = 0; i < 4; i++) {
            int dx = i % 2 == 0 ? -1 : 1;
            int dy = i < 2 ? -1 : 1;
            if (!walls.contains(wall.offset(dx, 0)) || !walls.contains(wall.offset(0, dy))) continue;
            var diagonal = wall.offset(dx, dy);
            if (walls.contains(diagonal)) continue;
            faces[SIDES.length + i] = map.get(diagonal) == null ? 1f : levels.getOrDefault(diagonal, 0f);
        }
        return faces;
    }

    static int wallShade(float[] faces, int x, int y) {
        float u = (float) x / (BLOCKS - 1);
        float v = (float) y / (BLOCKS - 1);
        float horizontal = Math.max(faces[0] * u, faces[1] * (1 - u));
        float vertical = Math.max(faces[2] * v, faces[3] * (1 - v));
        float exposure = Math.max(horizontal, vertical);
        for (int i = 0; i < 4; i++) {
            float strength = faces[SIDES.length + i];
            if (strength <= exposure) continue;
            float dx = i % 2 == 0 ? u : 1 - u;
            float dy = i < 2 ? v : 1 - v;
            exposure = Math.max(exposure, strength * (1 - (float) Math.hypot(dx, dy)));
        }
        return Math.round(STEPS * exposure);
    }

    static Map<Cell, Float> calculate(TileMap map, Set<Cell> walls, Iterable<TileMap.Tile> tiles) {
        var levels = new HashMap<Cell, Float>();
        for (var tile : tiles) {
            var cell = tile.cell();
            if (walls.contains(cell)) continue;
            for (var side : SIDES) {
                var neighbor = cell.offset(side[0], side[1]);
                if (map.get(neighbor) != null || walls.contains(neighbor)) continue;
                spread(cell, map, walls, levels);
                break;
            }
        }
        return levels;
    }

    private static void spread(Cell origin, TileMap map, Set<Cell> walls, Map<Cell, Float> levels) {
        var queue = new ArrayDeque<Cell>();
        var seen = new HashSet<Cell>();
        queue.add(origin);
        seen.add(origin);
        while (!queue.isEmpty()) {
            var cell = queue.remove();
            double distance = Math.hypot(cell.x() - origin.x(), cell.y() - origin.y());
            if (distance >= RANGE) continue;
            float falloff = 1 - (float) distance / RANGE;
            levels.merge(cell, falloff * falloff, Math::max);
            for (var side : SIDES) {
                var next = cell.offset(side[0], side[1]);
                if (map.get(next) != null && !walls.contains(next) && seen.add(next)) queue.add(next);
            }
        }
    }

    private void cache(Cell cell, Map<Cell, Float> levels) {
        if (effects.aoIntensity > 0) cacheOcclusion(cell);
        float[] samples = new float[9];
        float center = levels.getOrDefault(cell, 0f);
        for (int i = 0; i < samples.length; i++) {
            int dx = i % 3 - 1;
            int dy = i / 3 - 1;
            var neighbor = cell.offset(dx, dy);
            boolean blocked = walls.contains(cell.offset(dx, 0)) || walls.contains(cell.offset(0, dy)) || walls.contains(neighbor);
            samples[i] = blocked ? center : levels.getOrDefault(neighbor, center);
        }
        var colors = new Color[BLOCKS * BLOCKS];
        for (int i = 0; i < colors.length; i++) {
            colors[i] = palette[shade(samples, i % BLOCKS, i / BLOCKS)];
        }
        store(cell, colors);
    }

    // Keep floor shading separate from light samples used by sprites and directional shadows.
    private void cacheOcclusion(Cell cell) {
        float[] factors = null;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (dx == 0 && dy == 0) continue;
                if (!occluders.contains(cell.offset(dx, dy))) continue;
                if (dx != 0 && dy != 0 && (occluders.contains(cell.offset(dx, 0)) || occluders.contains(cell.offset(0, dy)))) continue;
                if (factors == null) {
                    factors = new float[BLOCKS * BLOCKS];
                    java.util.Arrays.fill(factors, 1);
                }
                for (int i = 0; i < factors.length; i++) {
                    float x = edgeDistance(i % BLOCKS, dx);
                    float y = edgeDistance(i / BLOCKS, dy);
                    float weight = Math.max(0, 1 - (float) Math.hypot(x, y) / effects.aoRadius);
                    factors[i] *= 1 - effects.aoIntensity * weight * weight;
                }
            }
        }
        if (factors != null) occlusion.put(cell, factors);
    }

    private static float edgeDistance(int block, int side) {
        if (side == 0) return 0;
        return (side < 0 ? block : BLOCKS - 1 - block) * BLOCK + BLOCK / 2f;
    }

    float[] occlusion(Cell cell) { return occlusion.get(cell); }

    private void store(Cell cell, Color[] colors) {
        for (var color : colors) {
            if (color != colors[0]) {
                blocks.put(cell, colors);
                return;
            }
        }
        blocks.put(cell, new Color[]{colors[0]});
    }

    static int shade(float[] samples, int x, int y) {
        float u = 0.5f + (x + 0.5f) / BLOCKS;
        float v = 0.5f + (y + 0.5f) / BLOCKS;
        int offset = (int) v * 3 + (int) u;
        u -= (int) u;
        v -= (int) v;
        float top = samples[offset] * (1 - u) + samples[offset + 1] * u;
        float bottom = samples[offset + 3] * (1 - u) + samples[offset + 4] * u;
        return Math.round((top * (1 - v) + bottom * v) * STEPS);
    }

    boolean receivesShadow(Cell cell) {
        return map.get(cell) != null && !walls.contains(cell);
    }

    float shadowDirection(float x, float y, Vector2 direction) {
        var cell = Cell.at(x, y);
        if (!receivesShadow(cell)) return 0;
        float localStrength = local.shadowDirection(x, y, direction);
        float sky = exposure(cell);
        if (localStrength >= sky) return localStrength;
        direction.set(exposure(cell.offset(-1, 0)) - exposure(cell.offset(1, 0)),
            exposure(cell.offset(0, -1)) - exposure(cell.offset(0, 1)));
        if (direction.isZero()) direction.set(0.6f, 0.8f);
        return sky;
    }

    private float exposure(Cell cell) {
        if (walls.contains(cell)) return 0;
        var colors = blocks.get(cell);
        if (colors == null) return palette[STEPS].b - palette[0].b;
        var center = colors.length == 1 ? colors[0] : colors[BLOCKS / 2 * BLOCKS + BLOCKS / 2];
        return center.b - palette[0].b;
    }

    public Color[] blocks(Cell cell) { return local.colors.getOrDefault(cell, blocks.get(cell)); }

    public Color tint(float x, float y) {
        var cell = Cell.at(x, y);
        var colors = blocks(cell);
        if (colors == null) return local.sample(x, y, cell, palette[STEPS]);
        if (colors.length == 1) return colors[0];
        int column = Math.floorMod((int) Math.floor(x / BLOCK), BLOCKS);
        int row = Math.floorMod((int) Math.floor(y / BLOCK), BLOCKS);
        return colors[row * BLOCKS + column];
    }

    @Override
    public void dispose() { chunks.dispose(); }
}
