package frontierstories.client.presentation.systems.sprites;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import frontierstories.common.simulation.TileMap.Cell;

import java.util.Map;
import java.util.function.IntFunction;

import static frontierstories.client.presentation.systems.LightingSystem.BLOCKS;

final class WallSprites {
    private final TextureRegion[][] corners = new TextureRegion[8][];

    final boolean foreground;

    WallSprites(IntFunction<TextureRegion[]> load, boolean foreground) {
        this.foreground = foreground;
        for (int mask = 0; mask < corners.length; mask++) {
            corners[mask] = load.apply(mask);
            if (corners[mask].length != 4) throw new IllegalArgumentException("Expected four wall corners for mask " + mask);
        }
    }

    void draw(Batch batch, Map<Cell, WallSprites> neighbors, Cell cell, float x, float y, float width, float height) {
        drawLit(batch, neighbors, cell, x, y, width, height, null, 0xFFFFFF);
    }

    void drawLit(Batch batch, Map<Cell, WallSprites> neighbors, Cell cell, float x, float y, float width, float height,
                 Color[] colors, int rgb) {
        boolean north = neighbors.get(cell.offset(0, -1)) == this;
        boolean east = neighbors.get(cell.offset(1, 0)) == this;
        boolean south = neighbors.get(cell.offset(0, 1)) == this;
        boolean west = neighbors.get(cell.offset(-1, 0)) == this;
        // The four RSI frames contain the SE, NW, NE and SW quadrants at their final offsets.
        var se = corners[mask(south, neighbors.get(cell.offset(1, 1)) == this, east)][0];
        var nw = corners[mask(north, neighbors.get(cell.offset(-1, -1)) == this, west)][1];
        var ne = corners[mask(east, neighbors.get(cell.offset(1, -1)) == this, north)][2];
        var sw = corners[mask(west, neighbors.get(cell.offset(-1, 1)) == this, south)][3];
        if (colors == null || colors.length == 1) {
            batch.draw(se, x, y, width, height);
            batch.draw(nw, x, y, width, height);
            batch.draw(ne, x, y, width, height);
            batch.draw(sw, x, y, width, height);
            return;
        }
        float w = width / BLOCKS;
        float h = height / BLOCKS;
        for (int row = 0; row < BLOCKS; row++) {
            for (int col = 0; col < BLOCKS; col++) {
                boolean left = col < BLOCKS / 2;
                var frame = row < BLOCKS / 2 ? (left ? nw : ne) : (left ? sw : se);
                var tint = colors[row * BLOCKS + col];
                batch.setColor(tint.r * (rgb >> 16 & 255) / 255f, tint.g * (rgb >> 8 & 255) / 255f,
                    tint.b * (rgb & 255) / 255f, 1);
                float du = (frame.getU2() - frame.getU()) / BLOCKS;
                float dv = (frame.getV() - frame.getV2()) / BLOCKS;
                float u = frame.getU() + col * du;
                float v = frame.getV2() + row * dv;
                batch.draw(frame.getTexture(), x + col * w, y + row * h, w, h, u, v, u + du, v + dv);
            }
        }
    }

    private static int mask(boolean first, boolean diagonal, boolean second) {
        return (first ? 1 : 0) | (diagonal ? 2 : 0) | (second ? 4 : 0);
    }
}
