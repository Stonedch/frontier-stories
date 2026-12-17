package frontierstories.client.presentation.systems;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.PresentationSystem;
import frontierstories.client.presentation.systems.sprites.SpriteRegistry;
import frontierstories.client.presentation.systems.sprites.TileSprites;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.TileMap;
import frontierstories.common.simulation.TileMap.Cell;

import static frontierstories.common.simulation.TileMap.SIZE;

public final class TileRenderSystem extends PresentationSystem {
    private final SpriteBatch batch = new SpriteBatch();

    private final TileMap map;

    private final SpriteRegistry sprites;

    public TileRenderSystem(PresentationContext context, TileMap map, SpriteRegistry sprites) {
        super(context);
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
        batch.begin();
        for (var tile : map.tiles()) {
            var cell = tile.cell();
            if (cell.x() < min.x() - 1 || cell.x() > max.x() + 1 || cell.y() < min.y() - 1 || cell.y() > max.y() + 1) continue;
            var art = sprites.tile(tile.id());
            if (art == null) continue;
            batch.draw(art.frame(cell), cell.x() * SIZE, cell.y() * SIZE);
            if (art.edge(0) == null) continue;
            drawEdge(art, cell, 0, 1, 0);
            drawEdge(art, cell, -1, 0, 1);
            drawEdge(art, cell, 0, -1, 2);
            drawEdge(art, cell, 1, 0, 3);
        }
        batch.end();
    }

    // The source strips face up and the corner sprites occupy the upper left.
    private void drawEdge(TileSprites art, Cell cell, int dx, int dy, int turn) {
        var side = cell.offset(dx, dy);
        if (map.get(side) != null) return;
        draw(art, side, turn, turn);
        var corner = side.offset(dy, -dx);
        if (map.get(corner) == null && map.get(cell.offset(dy, -dx)) == null) {
            draw(art, corner, turn + 4, turn);
        }
    }

    private void draw(TileSprites art, Cell cell, int index, int turn) {
        batch.draw(art.edge(index), cell.x() * SIZE, cell.y() * SIZE, SIZE / 2f, SIZE / 2f, SIZE, SIZE, 1, 1, turn * 90f);
    }

    @Override
    public void dispose() { batch.dispose(); }
}
