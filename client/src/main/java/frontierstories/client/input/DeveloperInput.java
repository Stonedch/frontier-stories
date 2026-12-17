package frontierstories.client.input;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.systems.sprites.SpriteRegistry;
import frontierstories.common.Identifier;
import frontierstories.common.ecs.Entity;
import frontierstories.common.prototypes.PrototypeRegistry;
import frontierstories.common.prototypes.PrototypeRegistry.TilePrototype;
import frontierstories.common.simulation.TileMap;
import frontierstories.common.simulation.TileMap.Cell;

import java.util.List;
import java.util.function.Consumer;

public final class DeveloperInput extends InputAdapter {
    private final PresentationContext context;

    private final PrototypeRegistry prototypes;

    private final SpriteRegistry sprites;

    private final Vector2 point = new Vector2();

    private Identifier prototype;

    private final TileMap tiles;

    private Identifier tile;

    private boolean erasing;

    private boolean painting;

    private Cell last;

    private boolean deleting;

    private Consumer<Entity> editor;

    public DeveloperInput(PresentationContext context, PrototypeRegistry prototypes, SpriteRegistry sprites, TileMap tiles) {
        this.context = context;
        this.tiles = tiles;
        this.prototypes = prototypes;
        this.sprites = sprites;
    }

    public List<Identifier> prototypes() {
        return prototypes.entityIds();
    }

    public Identifier prototype() { return prototype; }

    public List<TilePrototype> tiles() { return prototypes.tiles(); }

    public TextureRegion preview(Identifier id, Cell cell) {
        return sprites.tile(id).preview(cell);
    }

    public Identifier tile() { return tile; }

    public boolean erasing() { return erasing; }

    public boolean tiling() { return tile != null || erasing; }

    public void toggleTile(Identifier id) {
        boolean active = id.equals(tile);
        cancel();
        if (!active) tile = id;
    }

    public void toggleErase() {
        boolean active = erasing;
        cancel();
        erasing = !active;
    }

    public boolean deleting() { return deleting; }

    public boolean editing() { return editor != null; }

    public void toggleEdit(Consumer<Entity> openEditor) {
        boolean active = editing();
        cancel();
        if (!active) editor = openEditor;
    }

    public void toggleSpawn(Identifier id) {
        boolean active = id.equals(prototype);
        cancel();
        if (!active) prototype = id;
    }

    public void toggleDelete() {
        boolean active = deleting;
        cancel();
        deleting = !active;
    }

    public boolean cancel() {
        boolean active = prototype != null || deleting || editing() || tiling();
        tile = null;
        erasing = false;
        painting = false;
        last = null;
        editor = null;
        prototype = null;
        deleting = false;
        return active;
    }

    @Override
    public boolean touchDown(int x, int y, int pointer, int button) {
        if (pointer != 0 || (prototype == null && !deleting && !editing() && !tiling())) return false;
        if (button == Input.Buttons.RIGHT) return cancel();
        if (button != Input.Buttons.LEFT) return false;
        if (overUi(x, y)) return false;
        if (tiling()) {
            painting = true;
            paint(x, y);
            return true;
        }
        context.viewport().unproject(point.set(x, y));
        var registry = context.entityRegistry();
        if (prototype != null) {
            prototypes.spawn(prototype, registry, point.x, point.y);
        } else {
            Entity target = null;
            for (var entity : registry.entities()) {
                if (sprites.intersects(entity, point.x, point.y, point.x, point.y)) target = entity;
            }
            if (target != null && editing()) {
                var openEditor = editor;
                cancel();
                openEditor.accept(target);
            } else if (target != null && deleting) {
                registry.removeEntity(target);
            }
        }
        return true;
    }

    private boolean overUi(int x, int y) {
        var stage = context.stage();
        var hit = stage.screenToStageCoordinates(point.set(x, y));
        var actor = stage.hit(hit.x, hit.y, true);
        return actor != null && actor != stage.getRoot();
    }

    @Override
    public boolean touchDragged(int x, int y, int pointer) {
        if (pointer != 0 || !painting) return false;
        if (overUi(x, y)) last = null;
        else paint(x, y);
        return true;
    }

    @Override
    public boolean touchUp(int x, int y, int pointer, int button) {
        if (button != Input.Buttons.LEFT || !touchDragged(x, y, pointer)) return false;
        painting = false;
        last = null;
        return true;
    }

    public Cell hoveredCell(int x, int y) {
        return tiling() && !overUi(x, y) ? cellAt(x, y) : null;
    }

    private Cell cellAt(int x, int y) {
        context.viewport().unproject(point.set(x, y));
        return Cell.at(point.x, point.y);
    }

    private void paint(int x, int y) {
        var cell = cellAt(x, y);
        if (last == null) last = cell;
        int dx = cell.x() - last.x();
        int dy = cell.y() - last.y();
        int steps = Math.max(1, Math.max(Math.abs(dx), Math.abs(dy)));
        for (int i = 1; i <= steps; i++) {
            var next = last.offset(Math.round((float) dx * i / steps), Math.round((float) dy * i / steps));
            if (erasing) tiles.remove(next);
            else tiles.put(next, tile);
        }
        last = cell;
    }
}
