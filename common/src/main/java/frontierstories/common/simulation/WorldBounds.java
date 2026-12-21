package frontierstories.common.simulation;

import frontierstories.common.config.Settings;
import frontierstories.common.simulation.TileMap.Cell;

public final class WorldBounds extends Settings {
    private static final WorldBounds SETTINGS = new WorldBounds();

    public static final int LIMIT = SETTINGS.readInt("limit", TileMap.SIZE, Integer.MAX_VALUE);

    public static final int CHUNK_SIZE = SETTINGS.readInt("chunkSize", 1, Integer.MAX_VALUE);

    public static final int CELL_LIMIT = LIMIT / TileMap.SIZE;

    private WorldBounds() {
        super("/config/world.properties");
    }

    public static float clamp(float coordinate) {
        return Math.clamp(coordinate, -LIMIT, LIMIT);
    }

    public static boolean contains(float x, float y) {
        return Math.abs(x) <= LIMIT && Math.abs(y) <= LIMIT;
    }

    public static boolean contains(Cell cell) {
        return cell.x() >= -CELL_LIMIT && cell.x() < CELL_LIMIT && cell.y() >= -CELL_LIMIT && cell.y() < CELL_LIMIT;
    }
}
