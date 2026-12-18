package frontierstories.client.input;

import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.math.Vector2;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.common.components.MineableComponent;
import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.MovementComponent.Target;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.MiningSystem;
import frontierstories.common.simulation.MovementSystem.Order;
import frontierstories.common.simulation.TileMap.Cell;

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
        var input = context.inputService();
        boolean select = input.matchesButton(InputActions.SQUAD_SELECT, button);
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
        if (selecting) {
            context.viewport().unproject(world.set(pointer));
            if (dragging) context.viewport().unproject(origin.set(start));
            else origin.set(world);
            selection.selectWorld(context.entityRegistry().entities(), origin.x, origin.y, world.x, world.y,
                dragging, extend);
        } else {
            if (!dragging) {
                context.viewport().unproject(world.set(pointer));
                var wall = wallAt(Cell.at(world.x, world.y));
                if (wall != null) {
                    var members = ordered.stream().filter(this::canMove).toList();
                    context.events().publish(new MiningSystem.Order(playerId, members, wall));
                    return cancel();
                }
            }
            destinations().forEach((member, target) ->
                context.events().publish(new Order(playerId, member, target, extend)));
        }
        return cancel();
    }

    private Entity wallAt(Cell cell) {
        for (var entity : context.entityRegistry().entities()) {
            if (entity.get(MineableComponent.class) == null) continue;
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
        boolean active = activeButton != -1;
        selecting = false;
        activeButton = -1;
        ordered = List.of();
        dragging = false;
        return active;
    }

    public boolean selectionBox(Vector2 first, Vector2 last) {
        if (!selecting || !dragging) return false;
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
                targets.put(sorted.get(i), new Target(origin.x + axis.x * spacing * i, origin.y + axis.y * spacing * i));
            }
        } else {
            targets.put(members.getFirst(), new Target(world.x, world.y));
            int count = members.size() - 1;
            double radius = count <= 2 ? SPACING : Math.max(SPACING, SPACING / (2 * Math.sin(Math.PI / count)));
            for (int i = 0; i < count; i++) {
                double angle = 2 * Math.PI * i / count;
                targets.put(members.get(i + 1), new Target(world.x + (float) (radius * Math.cos(angle)),
                    world.y + (float) (radius * Math.sin(angle))));
            }
        }
        return targets;
    }
}
