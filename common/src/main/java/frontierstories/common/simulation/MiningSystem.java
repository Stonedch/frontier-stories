package frontierstories.common.simulation;

import frontierstories.common.Identifier;
import frontierstories.common.components.EquipmentComponent;
import frontierstories.common.components.InventoryComponent;
import frontierstories.common.components.MineableComponent;
import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.MovementComponent.Target;
import frontierstories.common.components.OwnerComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.components.TransformComponent.Direction;
import frontierstories.common.components.WorkComponent;
import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;
import frontierstories.common.event.EventRegistry.Subscription;
import frontierstories.common.simulation.TileMap.Cell;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

public final class MiningSystem implements SimulationSystem {
    public record Order(UUID playerId, List<Entity> members, Entity wall) { }

    public record Task(Entity wall, Cell cell, Target destination, float elapsed, boolean automatic) implements Component { }

    private static final Identifier PICKAXE = Identifier.parse("frontierstories:items/pickaxe");

    private final SimulationContext context;

    private final InventorySystem inventory;

    private final MovementCollision collision = new MovementCollision();

    private final Subscription orders;

    private float assignmentDelay;

    public MiningSystem(SimulationContext context) {
        this.context = context;
        inventory = new InventorySystem(context.entityRegistry());
        orders = context.events().subscribe(Order.class, this::order);
    }

    private Cell wallCell(Entity wall) {
        if (!context.entityRegistry().contains(wall) || wall.get(MineableComponent.class) == null) return null;
        var position = wall.get(TransformComponent.class);
        return position == null ? null : Cell.at(position.x(), position.y());
    }

    private static boolean isPickaxe(Entity item) {
        return item != null && PICKAXE.equals(item.prototypeId());
    }

    private static Entity pickaxe(Entity unit) {
        var held = EquipmentComponent.inHands(unit);
        if (isPickaxe(held)) return held;
        var pack = unit.get(InventoryComponent.class);
        if (pack == null) return null;
        for (var item : pack.items()) if (isPickaxe(item)) return item;
        return null;
    }

    private void order(Order order) {
        collision.refresh(context.entityRegistry().entities());
        assign(order, false);
    }

    private void assign(Order order, boolean automatic) {
        var cell = wallCell(order.wall());
        if (cell == null) return;
        var entities = context.entityRegistry().entities();
        var occupied = new HashSet<Target>();
        var occupiedCells = new HashSet<Cell>();
        for (var entity : entities) {
            var task = entity.get(Task.class);
            if (task == null || order.members().contains(entity)) continue;
            occupied.add(task.destination());
            occupiedCells.add(Cell.at(task.destination().x(), task.destination().y()));
        }
        var spots = approaches(cell);
        for (var unit : order.members()) {
            if (!MovementSystem.canOrder(context, unit, order.playerId())) continue;
            var tool = pickaxe(unit);
            if (tool == null) continue;
            var position = unit.get(TransformComponent.class);
            var start = new Target(position.x(), position.y());
            spots.sort(Comparator.comparing((Target point) -> context.tiles().get(Cell.at(point.x(), point.y())) == null)
                .thenComparing(point -> occupiedCells.contains(Cell.at(point.x(), point.y())))
                .thenComparing(occupied::contains)
                .thenComparing(point -> point.x() != cell.centerX() && point.y() != cell.centerY())
                .thenComparingDouble(point -> Math.hypot(start.x() - point.x(), start.y() - point.y())));
            for (var spot : spots) {
                var path = collision.path(context.tiles(), unit, start, spot);
                if (path.isEmpty()) continue;
                if (tool != EquipmentComponent.inHands(unit) && !inventory.equip(unit, tool)) break;
                unit.remove(MovementSystem.Rest.class);
                unit.add(unit.get(MovementComponent.class).withPath(path, false));
                unit.add(new Task(order.wall(), cell, spot, 0, automatic));
                occupied.add(spot);
                occupiedCells.add(Cell.at(spot.x(), spot.y()));
                break;
            }
        }
    }

    private static List<Target> approaches(Cell cell) {
        var spots = new ArrayList<Target>();
        float reach = TileMap.SIZE / 2f + 10;
        for (int side : new int[]{-1, 1}) {
            for (int offset : new int[]{0, -TileMap.SIZE / 4, TileMap.SIZE / 4}) {
                spots.add(new Target(cell.centerX() + side * reach, cell.centerY() + offset));
                spots.add(new Target(cell.centerX() + offset, cell.centerY() + side * reach));
            }
        }
        return spots;
    }

    private void assignMarkedWalls(Iterable<Entity> entities) {
        var walls = new ArrayList<Entity>();
        var busy = new HashSet<Entity>();
        var workers = new ArrayList<Entity>();
        for (var entity : entities) {
            var wall = entity.get(MineableComponent.class);
            if (wall != null && wall.orderedBy() != null && wallCell(entity) != null) walls.add(entity);
            var task = entity.get(Task.class);
            if (task != null) {
                busy.add(task.wall());
                continue;
            }
            if (!WorkComponent.isEnabled(entity) || entity.get(MovementSystem.Rest.class) != null) continue;
            var owner = entity.get(OwnerComponent.class);
            if (owner != null && MovementSystem.canOrder(context, entity, owner.playerId())
                    && entity.get(MovementComponent.class).route().isEmpty() && pickaxe(entity) != null) workers.add(entity);
        }
        walls.removeAll(busy);
        if (walls.isEmpty() || workers.isEmpty()) return;
        collision.refresh(entities);
        for (var worker : workers) {
            var player = worker.get(OwnerComponent.class).playerId();
            var position = worker.get(TransformComponent.class);
            walls.sort(Comparator.comparingDouble(wall -> {
                var target = wall.get(TransformComponent.class);
                return Math.hypot(target.x() - position.x(), target.y() - position.y());
            }));
            var candidates = walls.iterator();
            while (candidates.hasNext()) {
                var wall = candidates.next();
                if (!player.equals(wall.get(MineableComponent.class).orderedBy())) continue;
                assign(new Order(player, List.of(worker), wall), true);
                if (worker.get(Task.class) != null) {
                    candidates.remove();
                    break;
                }
            }
        }
    }

    private static boolean stillAssigned(Entity unit, Entity wall) {
        var owner = unit.get(OwnerComponent.class);
        var mineable = wall.get(MineableComponent.class);
        return WorkComponent.isEnabled(unit) && owner != null && mineable != null
            && owner.playerId().equals(mineable.orderedBy());
    }

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        if (!(delta > 0) || !Float.isFinite(delta)) return;
        assignmentDelay -= delta;
        if (assignmentDelay <= 0) {
            assignMarkedWalls(entities);
            assignmentDelay = 0.5f;
        }
        for (var unit : entities) {
            var task = unit.get(Task.class);
            if (task == null) continue;
            var movement = unit.get(MovementComponent.class);
            var position = unit.get(TransformComponent.class);
            if (movement == null || position == null || !task.cell().equals(wallCell(task.wall()))
                    || (task.automatic() && !stillAssigned(unit, task.wall()))
                    || !isPickaxe(EquipmentComponent.inHands(unit))) {
                unit.remove(Task.class);
                if (movement != null) unit.add(new MovementComponent(movement.groundSpeed(), movement.spaceSpeed()));
                continue;
            }
            if (!movement.route().isEmpty()) continue;
            if (position.x() != task.destination().x() || position.y() != task.destination().y()) {
                unit.remove(Task.class);
                continue;
            }
            float dx = task.cell().centerX() - position.x();
            float dy = task.cell().centerY() - position.y();
            var facing = Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? Direction.EAST : Direction.WEST)
                : (dy > 0 ? Direction.SOUTH : Direction.NORTH);
            if (position.direction() != facing) unit.add(new TransformComponent(position.x(), position.y(), facing));
            unit.add(new Task(task.wall(), task.cell(), task.destination(), task.elapsed() + delta, task.automatic()));
        }
    }

    @Override
    public void dispose() {
        orders.close();
    }
}
