package frontierstories.client.input;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.math.Vector2;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.common.components.BedComponent;
import frontierstories.common.components.GardenBedComponent;
import frontierstories.common.components.MineableComponent;
import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.MovementComponent.Target;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.WorkSystem;
import frontierstories.common.simulation.MovementSystem.Order;
import frontierstories.common.simulation.TileMap;
import frontierstories.common.simulation.TileMap.Cell;
import frontierstories.common.simulation.WorldBounds;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SquadInput extends InputAdapter {
    private static final float SPACING = 48f;

    private static final float DRAG_THRESHOLD = 6f;

    private final PresentationContext context;

    private final UUID playerId;

    private final SquadSelection selection;

    private boolean selecting;

    public enum AreaOrder { MINE, PLANT, HARVEST, CANCEL }

    private AreaOrder areaOrder;

    public AreaOrder areaOrder() { return areaOrder; }

    public void startAreaOrder(AreaOrder order) {
        cancel();
        areaOrder = order;
    }

    private boolean extend;

    private final Vector2 start = new Vector2();

    private final Vector2 pointer = new Vector2();

    private final Vector2 origin = new Vector2();

    private final Vector2 world = new Vector2();

    private List<Entity> ordered = List.of();

    private boolean dragging;

    private int activeButton = -1;

    public SquadInput(PresentationContext context, UUID playerId, SquadSelection selection) {
        this.context = context;
        this.playerId = playerId;
        this.selection = selection;
    }

    private boolean canMove(Entity member) {
        return selection.inActiveSquad(member)
            && member.get(TransformComponent.class) != null && member.get(MovementComponent.class) != null;
    }

    @Override
    public boolean touchDown(int x, int y, int pointerId, int button) {
        if (pointerId != 0) return false;
        if (areaOrder != null && button == Input.Buttons.RIGHT) return cancel();
        var input = context.inputService();
        boolean select = areaOrder != null ? button == Input.Buttons.LEFT : input.matchesButton(InputActions.SQUAD_SELECT, button);
        if (areaOrder != null && !select) return false;
        if (!select && !input.matchesButton(InputActions.SQUAD_MOVE, button)) return false;
        if (activeButton != -1) return true;
        var stage = context.stage();
        var point = stage.screenToStageCoordinates(world.set(x, y));
        var hit = stage.hit(point.x, point.y, true);
        if (hit != null && hit != stage.getRoot()) return false;
        selecting = select;
        extend = input.isPressed(InputActions.SQUAD_MULTI);
        if (!selecting) {
            ordered = selection.members().stream().filter(this::canMove).toList();
            if (ordered.isEmpty()) return false;
        }
        activeButton = button;
        start.set(x, y);
        pointer.set(start);
        context.viewport().unproject(origin.set(start));
        dragging = false;
        return true;
    }

    @Override
    public boolean touchDragged(int x, int y, int pointerId) {
        if (pointerId != 0 || activeButton == -1) return false;
        pointer.set(x, y);
        dragging |= pointer.dst2(start) >= DRAG_THRESHOLD * DRAG_THRESHOLD;
        return true;
    }

    @Override
    public boolean touchUp(int x, int y, int pointerId, int button) {
        if (button != activeButton || !touchDragged(x, y, pointerId)) return false;
        if (areaOrder != null) {
            markArea();
            return finishGesture();
        } else if (selecting) {
            context.viewport().unproject(world.set(pointer));
            if (dragging) context.viewport().unproject(origin.set(start));
            else origin.set(world);
            selection.selectWorld(context.entityRegistry().entities(), origin.x, origin.y, world.x, world.y,
                dragging, extend);
        } else {
            if (!dragging) {
                context.viewport().unproject(world.set(pointer));
                var cell = Cell.at(world.x, world.y);
                var targetEntity = entityAt(cell, MineableComponent.class);
                if (targetEntity == null) targetEntity = entityAt(cell, GardenBedComponent.class);
                if (targetEntity != null) {
                    var members = ordered.stream().filter(this::canMove).toList();
                    context.events().publish(new WorkSystem.Order(playerId, members, targetEntity));
                    return cancel();
                }
                var bed = entityAt(cell, BedComponent.class);
                if (bed != null) {
                    var position = bed.get(TransformComponent.class);
                    var target = new Target(position.x(), position.y());
                    ordered.stream().filter(this::canMove).findFirst().ifPresent(member ->
                        context.events().publish(new Order(playerId, member, target, extend, bed)));
                    return cancel();
                }
            }
            destinations().forEach((member, target) ->
                context.events().publish(new Order(playerId, member, target, extend)));
        }
        return cancel();
    }

    private void markArea() {
        context.viewport().unproject(world.set(pointer));
        var first = Cell.at(origin.x, origin.y);
        var last = Cell.at(world.x, world.y);
        var order = new MineableComponent(areaOrder == AreaOrder.CANCEL ? null : playerId);
        for (var entity : context.entityRegistry().entities()) {
            var mineable = entity.get(MineableComponent.class);
            var garden = entity.get(GardenBedComponent.class);
            if (mineable == null && garden == null) continue;
            var position = entity.get(TransformComponent.class);
            if (position == null) continue;
            var cell = Cell.at(position.x(), position.y());
            if (cell.x() < Math.min(first.x(), last.x()) || cell.x() > Math.max(first.x(), last.x())
                    || cell.y() < Math.min(first.y(), last.y()) || cell.y() > Math.max(first.y(), last.y())) continue;
            if ((areaOrder == AreaOrder.MINE || areaOrder == AreaOrder.CANCEL) && mineable != null
                    && (mineable.orderedBy() == null || playerId.equals(mineable.orderedBy()))) entity.add(order);
            if (garden == null || garden.orderedBy() != null && !playerId.equals(garden.orderedBy())) continue;
            if (areaOrder == AreaOrder.PLANT && garden.crop() == null
                    || areaOrder == AreaOrder.HARVEST && garden.readyToHarvest()
                    || areaOrder == AreaOrder.CANCEL && garden.orderedBy() != null) {
                entity.add(garden.withOrder(areaOrder == AreaOrder.CANCEL ? null : playerId));
            }
        }
    }

    public boolean miningBox(Vector2 first, Vector2 last) {
        if (areaOrder == null || activeButton == -1) return false;
        context.viewport().unproject(world.set(pointer));
        var a = Cell.at(origin.x, origin.y);
        var b = Cell.at(world.x, world.y);
        int limit = WorldBounds.CELL_LIMIT;
        first.set(Math.max(-limit, Math.min(a.x(), b.x())) * TileMap.SIZE,
            Math.max(-limit, Math.min(a.y(), b.y())) * TileMap.SIZE);
        last.set(Math.min(limit, Math.max(a.x(), b.x()) + 1) * TileMap.SIZE,
            Math.min(limit, Math.max(a.y(), b.y()) + 1) * TileMap.SIZE);
        return first.x < last.x && first.y < last.y;
    }

    private Entity entityAt(Cell cell, Class<? extends Component> type) {
        for (var entity : context.entityRegistry().entities()) {
            if (entity.get(type) == null) continue;
            var position = entity.get(TransformComponent.class);
            if (position != null && cell.equals(Cell.at(position.x(), position.y()))) return entity;
        }
        return null;
    }

    @Override
    public boolean touchCancelled(int x, int y, int pointerId, int button) {
        return pointerId == 0 && button == activeButton && cancel();
    }

    public boolean cancel() {
        boolean marking = areaOrder != null;
        areaOrder = null;
        return finishGesture() || marking;
    }

    private boolean finishGesture() {
        boolean active = activeButton != -1;
        selecting = false;
        activeButton = -1;
        ordered = List.of();
        dragging = false;
        return active;
    }

    public boolean selectionBox(Vector2 first, Vector2 last) {
        if (areaOrder != null || !selecting || !dragging) return false;
        context.stage().screenToStageCoordinates(first.set(start));
        context.stage().screenToStageCoordinates(last.set(pointer));
        return true;
    }

    public boolean appendingRoute() {
        return !ordered.isEmpty() && extend;
    }

    public Map<Entity, Target> preview() {
        return dragging && !selecting ? destinations() : Map.of();
    }

    private Map<Entity, Target> destinations() {
        context.viewport().unproject(world.set(pointer));
        var members = ordered.stream().filter(this::canMove).toList();
        if (members.isEmpty()) return Map.of();
        var targets = new LinkedHashMap<Entity, Target>();
        if (dragging && members.size() > 1) {
            var axis = new Vector2(world).sub(origin);
            float spacing = Math.max(SPACING, axis.len() / (members.size() - 1));
            if (axis.isZero()) axis.set(1, 0);
            axis.nor();
            var sorted = members.stream().sorted(Comparator.comparingDouble(member -> {
                var position = member.get(TransformComponent.class);
                return axis.dot(position.x(), position.y());
            })).toList();
            for (int i = 0; i < sorted.size(); i++) {
                targets.put(sorted.get(i), destination(origin.x + axis.x * spacing * i, origin.y + axis.y * spacing * i));
            }
        } else {
            targets.put(members.getFirst(), destination(world.x, world.y));
            int count = members.size() - 1;
            double radius = count <= 2 ? SPACING : Math.max(SPACING, SPACING / (2 * Math.sin(Math.PI / count)));
            for (int i = 0; i < count; i++) {
                double angle = 2 * Math.PI * i / count;
                targets.put(members.get(i + 1), destination(world.x + (float) (radius * Math.cos(angle)),
                    world.y + (float) (radius * Math.sin(angle))));
            }
        }
        return targets;
    }

    private Target destination(float x, float y) {
        return new Target(WorldBounds.clamp(x), WorldBounds.clamp(y));
    }
}
