package frontierstories.client.input;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.utils.Scaling;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.systems.sprites.BodySpriteSystem;
import frontierstories.client.presentation.systems.sprites.SpriteRegistry;
import frontierstories.common.Identifier;
import frontierstories.common.components.GridPlacementComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.ecs.EntityRegistry;
import frontierstories.common.prototypes.PrototypeRegistry;
import frontierstories.common.prototypes.PrototypeRegistry.TilePrototype;
import frontierstories.common.simulation.TileMap;
import frontierstories.common.simulation.TileTemplate;
import frontierstories.common.simulation.GameState;
import frontierstories.common.simulation.TileMap.Cell;
import frontierstories.common.simulation.WorldBounds;

import java.util.List;
import java.util.function.Consumer;

public final class DeveloperInput extends InputAdapter {
    private final PresentationContext context;

    private final PrototypeRegistry prototypes;

    private final SpriteRegistry sprites;

    private final Vector2 point = new Vector2();

    private final Vector2 rotationStart = new Vector2();

    private int rotationButton = -1;

    private boolean draggingCamera;

    private Identifier prototype;

    private Entity ghost;

    private TileTemplate selected;

    private boolean selecting;

    private Cell selectionStart;

    private TileTemplate.Area area;

    private GameState template;

    private final BodySpriteSystem bodies;

    private final TileMap tiles;

    private Identifier tile;

    private boolean erasing;

    private boolean painting;

    private Cell last;

    private boolean deleting;

    private final Vector2 lastDelete = new Vector2();

    private boolean duplicating;

    private Consumer<Entity> editor;

    public DeveloperInput(PresentationContext context, PrototypeRegistry prototypes, SpriteRegistry sprites,
                          TileMap tiles, BodySpriteSystem bodies) {
        this.context = context;
        this.bodies = bodies;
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

    public Stack preview(Identifier id) {
        var icon = new Stack();
        var entity = previewEntity(id);
        var sprite = BodySpriteSystem.renderedSprite(entity);
        if (sprite == null) return icon;
        var position = entity.get(TransformComponent.class);
        var direction = position == null ? TransformComponent.Direction.SOUTH : position.direction();
        for (var layer : sprite.layers()) {
            var frame = new TextureRegion(sprites.frame(layer.sprite(), direction));
            if (frame.isFlipY()) frame.flip(false, true);
            var image = new Image(frame);
            image.setScaling(Scaling.fit);
            int rgb = layer.rgb();
            image.setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, 1);
            icon.add(image);
        }
        return icon;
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

    public boolean duplicating() { return duplicating; }

    public boolean choosingSource() { return duplicating && ghost == null; }

    public void toggleDuplicate() {
        boolean active = duplicating;
        cancel();
        duplicating = !active;
    }

    public boolean editing() { return editor != null; }

    public void toggleEdit(Consumer<Entity> openEditor) {
        boolean active = editing();
        cancel();
        if (!active) editor = openEditor;
    }

    public void toggleSpawn(Identifier id) {
        boolean active = id.equals(prototype);
        cancel();
        if (active) return;
        prototype = id;
        ghost = previewEntity(id);
    }

    private Entity previewEntity(Identifier id) {
        var preview = new EntityRegistry();
        var entity = prototypes.instantiate(id, preview, 0, 0);
        bodies.update(preview.entities(), 0);
        return entity;
    }

    public GameState template() { return template; }

    public boolean selecting() { return selecting; }

    public TileTemplate.Area area() { return area; }

    public void toggleSelection() {
        boolean active = selecting;
        cancel();
        selecting = !active;
    }

    public TileTemplate.Draft captureSelection() {
        return area.capture(tiles, context.entityRegistry());
    }

    public void selectTemplate(TileTemplate source) {
        cancel();
        var preview = new GameState();
        source.restore(preview, prototypes);
        bodies.update(preview.entities.entities(), 0);
        selected = source;
        template = preview;
    }

    public void toggleDelete() {
        boolean active = deleting;
        cancel();
        deleting = !active;
    }

    public boolean active() {
        return selecting || template != null || prototype != null || duplicating || deleting || editing() || tiling();
    }

    public boolean cancel() {
        boolean active = active();
        duplicating = false;
        tile = null;
        erasing = false;
        painting = false;
        last = null;
        editor = null;
        prototype = null;
        ghost = null;
        rotationButton = -1;
        selected = null;
        selecting = false;
        selectionStart = null;
        area = null;
        template = null;
        deleting = false;
        return active;
    }

    private boolean rotate() {
        var position = ghost.get(TransformComponent.class);
        if (position == null) return false;
        var directions = TransformComponent.Direction.values();
        var next = directions[(position.direction().ordinal() + 1) % directions.length];
        ghost.add(new TransformComponent(position.x(), position.y(), next));
        return true;
    }

    @Override
    public boolean keyDown(int keycode) {
        return ghost != null && context.inputService().matchesKey(InputActions.ROTATE_ENTITY, keycode) && rotate();
    }

    @Override
    public boolean touchDown(int x, int y, int pointer, int button) {
        if (pointer != 0 || !active()) return false;
        var input = context.inputService();
        if (ghost != null && input.matchesButton(InputActions.ROTATE_ENTITY, button) && !overUi(x, y)) {
            if (!input.matchesButton(InputActions.CAMERA_DRAG, button)) return rotate();
            rotationStart.set(x, y);
            rotationButton = button;
            draggingCamera = false;
            return false;
        }
        if (button == Input.Buttons.RIGHT) return cancel();
        if (button != Input.Buttons.LEFT) return false;
        if (overUi(x, y)) return false;
        if (selecting) {
            var cell = cellAt(x, y);
            if (WorldBounds.contains(cell)) {
                selectionStart = cell;
                area = TileTemplate.Area.between(cell, cell);
            }
            return true;
        }
        if (selected != null) {
            var origin = hoveredCell(x, y);
            if (origin != null) selected.spawn(tiles, context.entityRegistry(), origin, prototypes);
            return true;
        }
        if (tiling() || placingOnGrid() || deleting) {
            painting = true;
            paint(x, y);
            return true;
        }
        context.viewport().unproject(point.set(x, y));
        if (!WorldBounds.contains(point.x, point.y)) return true;
        if (ghost != null) {
            spawn(point.x, point.y);
        } else {
            var target = targetAt(point.x, point.y);
            if (target != null && choosingSource() && target.get(TransformComponent.class) != null) {
                var preview = new EntityRegistry();
                ghost = GameState.duplicate(target, preview, 0, 0);
                bodies.update(preview.entities(), 0);
            } else if (target != null && editing()) {
                var openEditor = editor;
                cancel();
                openEditor.accept(target);
            }
        }
        return true;
    }

    private void spawn(float x, float y) {
        if (duplicating) {
            var copy = GameState.duplicate(ghost, context.entityRegistry(), x, y);
            prototypes.resolveItem(copy, context.entityRegistry());
        } else {
            var entity = prototypes.spawn(prototype, context.entityRegistry(), x, y);
            var preview = ghost.get(TransformComponent.class);
            var position = entity == null ? null : entity.get(TransformComponent.class);
            if (position != null && preview != null && position.direction() != preview.direction()) {
                entity.add(new TransformComponent(position.x(), position.y(), preview.direction()));
            }
        }
    }

    public boolean placingOnGrid() {
        return ghost != null && ghost.get(GridPlacementComponent.class) != null;
    }

    private boolean occupied(Cell cell) {
        for (var entity : context.entityRegistry().entities()) {
            if (entity.get(GridPlacementComponent.class) == null) continue;
            var position = entity.get(TransformComponent.class);
            if (position != null && cell.equals(Cell.at(position.x(), position.y()))) return true;
        }
        return false;
    }

    private Entity targetAt(float x, float y) {
        Entity target = null;
        for (var entity : context.entityRegistry().entities()) {
            if (entity.get(GridPlacementComponent.class) != null) {
                var position = entity.get(TransformComponent.class);
                if (position != null && Cell.at(x, y).equals(Cell.at(position.x(), position.y()))) target = entity;
            } else if (sprites.intersects(entity, x, y, x, y)) {
                target = entity;
            }
        }
        return target;
    }

    public Entity hoveredEntity(int x, int y) {
        if ((ghost == null && !deleting) || overUi(x, y)) return null;
        context.viewport().unproject(point.set(x, y));
        if (!WorldBounds.contains(point.x, point.y)) return null;
        if (deleting) return targetAt(point.x, point.y);
        var position = ghost.get(TransformComponent.class);
        var cell = Cell.at(point.x, point.y);
        if (position == null || (placingOnGrid() && (!WorldBounds.contains(cell) || occupied(cell)))) return null;
        ghost.add(GridPlacementComponent.place(ghost, new TransformComponent(point.x, point.y, position.direction())));
        return ghost;
    }

    private boolean overUi(int x, int y) {
        var stage = context.stage();
        var hit = stage.screenToStageCoordinates(point.set(x, y));
        var actor = stage.hit(hit.x, hit.y, true);
        return actor != null && actor != stage.getRoot();
    }

    @Override
    public boolean touchDragged(int x, int y, int pointer) {
        if (pointer == 0 && rotationButton != -1) {
            draggingCamera |= rotationStart.dst(x, y) >= 6f;
            return false;
        }
        if (pointer == 0 && selectionStart != null) {
            var cell = cellAt(x, y);
            if (WorldBounds.contains(cell)) area = TileTemplate.Area.between(selectionStart, cell);
            return true;
        }
        if (pointer != 0 || !painting) return false;
        if (overUi(x, y)) last = null;
        else paint(x, y);
        return true;
    }

    @Override
    public boolean touchUp(int x, int y, int pointer, int button) {
        if (pointer == 0 && button == rotationButton) {
            rotationButton = -1;
            if (!draggingCamera && rotationStart.dst(x, y) < 6f && !overUi(x, y)) rotate();
            return false;
        }
        if (button != Input.Buttons.LEFT || !touchDragged(x, y, pointer)) return false;
        selectionStart = null;
        painting = false;
        last = null;
        return true;
    }

    public Cell hoveredCell(int x, int y) {
        if ((template == null && !tiling()) || overUi(x, y)) return null;
        var anchor = cellAt(x, y);
        if (!WorldBounds.contains(anchor)) return null;
        if (template == null) return anchor;
        for (var tile : template.tiles.tiles()) {
            if (!WorldBounds.contains(anchor.offset(tile.cell().x(), tile.cell().y()))) return null;
        }
        for (var entity : template.entities.entities()) {
            var position = entity.get(TransformComponent.class);
            if (position == null) continue;
            float px = position.x() + anchor.x() * TileMap.SIZE;
            float py = position.y() + anchor.y() * TileMap.SIZE;
            if (!WorldBounds.contains(px, py)) return null;
            if (entity.get(GridPlacementComponent.class) != null && !WorldBounds.contains(Cell.at(px, py))) return null;
        }
        return anchor;
    }

    private Cell cellAt(int x, int y) {
        context.viewport().unproject(point.set(x, y));
        return Cell.at(point.x, point.y);
    }

    private void paint(int x, int y) {
        var cell = cellAt(x, y);
        if (deleting) {
            if (!WorldBounds.contains(point.x, point.y)) {
                last = null;
                return;
            }
            if (last == null) lastDelete.set(point);
            else if (lastDelete.equals(point)) return;
            int steps = Math.max(1, (int) Math.ceil(lastDelete.dst(point) / TileMap.SIZE));
            for (int i = 1; i <= steps; i++) {
                float t = (float) i / steps;
                var target = targetAt(lastDelete.x + (point.x - lastDelete.x) * t,
                    lastDelete.y + (point.y - lastDelete.y) * t);
                if (target != null) context.entityRegistry().removeEntity(target);
            }
            lastDelete.set(point);
            last = cell;
            return;
        }
        if (cell.equals(last)) return;
        if (last == null) last = cell;
        int dx = cell.x() - last.x();
        int dy = cell.y() - last.y();
        int steps = Math.max(1, Math.max(Math.abs(dx), Math.abs(dy)));
        for (int i = 1; i <= steps; i++) {
            var next = last.offset(Math.round((float) dx * i / steps), Math.round((float) dy * i / steps));
            if (!WorldBounds.contains(next)) continue;
            if (placingOnGrid()) {
                if (!occupied(next)) spawn(next.centerX(), next.centerY());
            } else if (erasing) tiles.remove(next);
            else tiles.put(next, tile);
        }
        last = cell;
    }
}
