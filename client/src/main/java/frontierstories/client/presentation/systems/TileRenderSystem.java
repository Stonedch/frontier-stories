package frontierstories.client.presentation.systems;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.PresentationSystem;
import frontierstories.client.presentation.systems.sprites.SpriteRegistry;
import frontierstories.client.presentation.systems.sprites.TileSprites;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.TileMap;
import frontierstories.common.simulation.TileMap.Cell;
import frontierstories.common.simulation.TileMap.Tile;

import java.util.ArrayList;

import static frontierstories.client.presentation.systems.LightingSystem.BLOCK;
import static frontierstories.client.presentation.systems.LightingSystem.BLOCKS;
import static frontierstories.common.simulation.TileMap.SIZE;

public final class TileRenderSystem extends PresentationSystem {
    private final SpriteBatch batch = new SpriteBatch();

    private final ArrayList<Tile> edgeTiles = new ArrayList<>();

    private final TileMap map;

    private final SpriteRegistry sprites;

    private final LightingSystem lighting;

    public TileRenderSystem(PresentationContext context, TileMap map, SpriteRegistry sprites, LightingSystem lighting) {
        super(context);
        this.lighting = lighting;
        this.map = map;
        this.sprites = sprites;
    }

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        var camera = (OrthographicCamera) context().viewport().getCamera();
        float width = camera.viewportWidth * camera.zoom / 2;
        float height = camera.viewportHeight * camera.zoom / 2;
        var min = Cell.at(camera.position.x - width, camera.position.y - height);
        var max = Cell.at(camera.position.x + width, camera.position.y + height);
        batch.setProjectionMatrix(camera.combined);
        edgeTiles.clear();
        batch.begin();
        for (var tile : lighting.chunks().visibleTiles()) {
            var cell = tile.cell();
            if (cell.x() < min.x() - 1 || cell.x() > max.x() + 1 || cell.y() < min.y() - 1 || cell.y() > max.y() + 1) continue;
            var art = sprites.tile(tile.id());
            if (art == null) continue;
            draw(art.frame(cell), cell, 0);
            if (art.edge(0) != null) edgeTiles.add(tile);
        }
        for (var tile : edgeTiles) {
            var cell = tile.cell();
            var art = sprites.tile(tile.id());
            drawEdge(art, cell, 0, 1, 0);
            drawEdge(art, cell, -1, 0, 1);
            drawEdge(art, cell, 0, -1, 2);
            drawEdge(art, cell, 1, 0, 3);
        }
        batch.end();
    }

    private void draw(TextureRegion frame, Cell cell, int turn) {
        var colors = lighting.blocks(cell);
        var occlusion = lighting.occlusion(cell);
        float left = cell.x() * (float) SIZE;
        float top = cell.y() * (float) SIZE;
        if (colors.length == 1 && occlusion == null) {
            batch.setColor(colors[0]);
            if (turn == 0) batch.draw(frame, left, top);
            else batch.draw(frame, left, top, SIZE / 2f, SIZE / 2f, SIZE, SIZE, 1, 1, turn * 90f);
            return;
        }
        for (int i = 0; i < BLOCKS * BLOCKS; i++) {
            int index = worldBlock(i, turn);
            float x = left + (index % BLOCKS) * BLOCK;
            float y = top + (index / BLOCKS) * BLOCK;
            int srcX = frame.getRegionX() + (i % BLOCKS) * BLOCK;
            int srcY = frame.getRegionY() - SIZE + (i / BLOCKS) * BLOCK;
            var color = colors.length == 1 ? colors[0] : colors[index];
            float factor = occlusion == null ? 1 : occlusion[index];
            batch.setColor(color.r * factor, color.g * factor, color.b * factor, color.a);
            batch.draw(frame.getTexture(), x, y, BLOCK / 2f, BLOCK / 2f, BLOCK, BLOCK, 1, 1, turn * 90f,
                srcX, srcY, BLOCK, BLOCK, false, true);
        }
    }

    // Rotate the artwork while keeping the light samples aligned with the world.
    static int worldBlock(int index, int turn) {
        int x = index % BLOCKS;
        int y = index / BLOCKS;
        return switch (turn) {
            case 1 -> x * BLOCKS + BLOCKS - 1 - y;
            case 2 -> BLOCKS * BLOCKS - 1 - index;
            case 3 -> (BLOCKS - 1 - x) * BLOCKS + y;
            default -> index;
        };
    }

    // The source strips face up and the corner sprites occupy the upper left.
    private void drawEdge(TileSprites art, Cell cell, int dx, int dy, int turn) {
        var side = cell.offset(dx, dy);
        if (sameTile(art, side)) return;
        draw(art.edge(turn), side, turn);
        var corner = side.offset(dy, -dx);
        if (!sameTile(art, corner) && !sameTile(art, cell.offset(dy, -dx))) {
            draw(art.edge(turn + 4), corner, turn);
        }
    }

    private boolean sameTile(TileSprites art, Cell cell) {
        var tile = map.get(cell);
        return tile != null && sprites.tile(tile.id()) == art;
    }

    @Override
    public void dispose() { batch.dispose(); }
}
