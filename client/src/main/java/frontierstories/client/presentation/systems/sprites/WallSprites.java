package frontierstories.client.presentation.systems.sprites;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import frontierstories.common.simulation.TileMap.Cell;

import java.util.Map;
import java.util.function.IntFunction;

final class WallSprites {
    private final TextureRegion[][] corners = new TextureRegion[8][];

    WallSprites(IntFunction<TextureRegion[]> load) {
        for (int mask = 0; mask < corners.length; mask++) {
            corners[mask] = load.apply(mask);
            if (corners[mask].length != 4) throw new IllegalArgumentException("Expected four wall corners for mask " + mask);
        }
    }

    void draw(Batch batch, Map<Cell, WallSprites> neighbors, Cell cell, float x, float y, float width, float height) {
        boolean north = neighbors.get(cell.offset(0, -1)) == this;
        boolean east = neighbors.get(cell.offset(1, 0)) == this;
        boolean south = neighbors.get(cell.offset(0, 1)) == this;
        boolean west = neighbors.get(cell.offset(-1, 0)) == this;
        // The four RSI frames contain the SE, NW, NE and SW quadrants at their final offsets.
        batch.draw(corners[mask(south, neighbors.get(cell.offset(1, 1)) == this, east)][0], x, y, width, height);
        batch.draw(corners[mask(north, neighbors.get(cell.offset(-1, -1)) == this, west)][1], x, y, width, height);
        batch.draw(corners[mask(east, neighbors.get(cell.offset(1, -1)) == this, north)][2], x, y, width, height);
        batch.draw(corners[mask(west, neighbors.get(cell.offset(-1, 1)) == this, south)][3], x, y, width, height);
    }

    private static int mask(boolean first, boolean diagonal, boolean second) {
        return (first ? 1 : 0) | (diagonal ? 2 : 0) | (second ? 4 : 0);
    }
}
