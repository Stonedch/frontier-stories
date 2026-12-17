package frontierstories.client.presentation.systems.sprites;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import frontierstories.common.prototypes.PrototypeRegistry.TilePrototype;
import frontierstories.common.simulation.TileMap.Cell;

import java.util.List;

import static frontierstories.common.simulation.TileMap.SIZE;

public final class TileSprites {
    private static final List<String> EDGES = List.of("double_edge_N", "double_edge_E", "double_edge_S", "double_edge_W",
        "single_edge_NW", "single_edge_NE", "single_edge_SE", "single_edge_SW");

    private final TextureRegion[] variants;

    private final TextureRegion[] previews;

    private final TextureRegion[] edges = new TextureRegion[EDGES.size()];

    private static String path(String name) { return "assets/tiles/" + name + ".png"; }

    static void queue(AssetManager assets, TilePrototype tile) {
        assets.load(path(tile.sprite()), Texture.class);
        if (tile.edges() != null) {
            for (String edge : EDGES) assets.load(path(tile.edges() + "/" + edge), Texture.class);
        }
    }

    TileSprites(AssetManager assets, TilePrototype tile) {
        var texture = assets.get(path(tile.sprite()), Texture.class);
        if (texture.getWidth() % SIZE != 0 || texture.getHeight() != SIZE) {
            throw new IllegalArgumentException("Invalid tile sheet: " + tile.sprite());
        }
        previews = TextureRegion.split(texture, SIZE, SIZE)[0];
        variants = new TextureRegion[previews.length];
        for (int i = 0; i < variants.length; i++) {
            variants[i] = new TextureRegion(previews[i]);
            variants[i].flip(false, true);
        }
        if (tile.edges() == null) return;
        for (int i = 0; i < edges.length; i++) {
            var edge = assets.get(path(tile.edges() + "/" + EDGES.get(i)), Texture.class);
            edges[i] = new TextureRegion(edge);
            edges[i].flip(false, true);
        }
    }

    private int variant(Cell cell) {
        int hash = cell.x() * 73856093 ^ cell.y() * 19349663;
        return Math.floorMod(hash ^ (hash >>> 16), variants.length);
    }

    public TextureRegion frame(Cell cell) { return variants[variant(cell)]; }

    public TextureRegion preview(Cell cell) { return previews[variant(cell)]; }

    public TextureRegion edge(int index) { return edges[index]; }
}
