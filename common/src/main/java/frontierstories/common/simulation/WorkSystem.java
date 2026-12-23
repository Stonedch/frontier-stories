package frontierstories.common.simulation;

import frontierstories.common.Identifier;
import frontierstories.common.components.EquipmentComponent;
import frontierstories.common.components.GardenBedComponent;
import frontierstories.common.components.InventoryComponent;
import frontierstories.common.components.MineableComponent;
import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.MovementComponent.Target;
import frontierstories.common.components.OwnerComponent;
import frontierstories.common.components.PrioritiesComponent;
import frontierstories.common.components.PrioritiesComponent.Priority;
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

public final class WorkSystem implements SimulationSystem {
    public record Order(UUID playerId, List<Entity> members, Entity target) { }

    public enum Kind {
        MINE, PLANT, HARVEST;

        static Kind of(Entity target) {
            var bed = target.get(GardenBedComponent.class);
            if (bed == null) return target.get(MineableComponent.class) == null ? null : MINE;
            if (bed.crop() == null) return PLANT;
            return bed.readyToHarvest() ? HARVEST : null;
        }

        Priority priority(PrioritiesComponent priorities) {
            return switch (this) {
                case MINE -> priorities.mineOre();
                case PLANT -> priorities.planting();
                case HARVEST -> priorities.harvesting();
            };
        }
    }

    public record Task(Entity target, Cell cell, Target destination, float elapsed, boolean automatic,
                       Kind kind) implements Component {
        Priority priority(PrioritiesComponent priorities) {
            return kind.priority(priorities);
        }
    }

    private static final Identifier PICKAXE = Identifier.parse("frontierstories:items/pickaxe");

    private final SimulationContext context;

    private final InventorySystem inventory;

    private final List<Entity> harvesters = new ArrayList<>();

    private final MovementCollision collision = new MovementCollision();

    private final Subscription orders;

    private float assignmentDelay;

    public WorkSystem(SimulationContext context) {
        this.context = context;
        inventory = new InventorySystem(context.entityRegistry());
        orders = context.events().subscribe(Order.class, this::order);
    }

    private Cell targetCell(Entity target) {
        if (!context.entityRegistry().contains(target)) return null;
        var position = target.get(TransformComponent.class);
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
        var cell = targetCell(order.target());
        if (cell == null) return;
        var bed = order.target().get(GardenBedComponent.class);
        var kind = Kind.of(order.target());
        if (kind == null || bed != null && bed.orderedBy() != null && !order.playerId().equals(bed.orderedBy())) return;
        var entities = context.entityRegistry().entities();
        var occupied = new HashSet<Target>();
        var occupiedCells = new HashSet<Cell>();
        for (var entity : entities) {
            var task = entity.get(Task.class);
            if (task == null) continue;
            if (bed != null && task.target() == order.target()) return;
            if (order.members().contains(entity)) continue;
            occupied.add(task.destination());
            occupiedCells.add(Cell.at(task.destination().x(), task.destination().y()));
        }
        var spots = approaches(cell);
        for (var unit : order.members()) {
            if (!MovementSystem.canOrder(context, unit, order.playerId())) continue;
            var tool = kind == Kind.MINE ? pickaxe(unit) : null;
            if (kind == Kind.MINE && tool == null || kind == Kind.PLANT && Planting.seed(unit, bed) == null) continue;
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
                if (bed == null && tool != EquipmentComponent.inHands(unit) && !inventory.equip(unit, tool)) break;
                unit.remove(MovementSystem.Rest.class);
                unit.add(unit.get(MovementComponent.class).withPath(path, false));
                unit.add(new Task(order.target(), cell, spot, 0, automatic, kind));
                if (bed != null) return;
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

    private void assignMarkedTargets(Iterable<Entity> entities) {
        var targets = new ArrayList<Entity>();
        var busy = new HashSet<Entity>();
        var workers = new ArrayList<Entity>();
        for (var entity : entities) {
            var wall = entity.get(MineableComponent.class);
            var bed = entity.get(GardenBedComponent.class);
            if ((wall != null && wall.orderedBy() != null || bed != null && bed.orderedBy() != null)
                    && Kind.of(entity) != null && targetCell(entity) != null) targets.add(entity);
            var task = entity.get(Task.class);
            if (task != null) {
                busy.add(task.target());
                continue;
            }
            if (!WorkComponent.isEnabled(entity) || entity.get(MovementSystem.Rest.class) != null) continue;
            var owner = entity.get(OwnerComponent.class);
            if (owner != null && MovementSystem.canOrder(context, entity, owner.playerId())
                    && entity.get(MovementComponent.class).route().isEmpty()) workers.add(entity);
        }
        targets.removeAll(busy);
        if (targets.isEmpty() || workers.isEmpty()) return;
        collision.refresh(entities);
        for (var worker : workers) {
            var player = worker.get(OwnerComponent.class).playerId();
            var position = worker.get(TransformComponent.class);
            var priorities = PrioritiesComponent.of(worker);
            var candidates = new ArrayList<Entity>();
            boolean canMine = pickaxe(worker) != null;
            for (var target : targets) {
                var bed = target.get(GardenBedComponent.class);
                if (bed != null) {
                    var kind = Kind.of(target);
                    if (kind.priority(priorities) != Priority.OFF && player.equals(bed.orderedBy())
                            && (kind == Kind.HARVEST || Planting.seed(worker, bed) != null)) candidates.add(target);
                } else if (canMine && player.equals(target.get(MineableComponent.class).orderedBy())) {
                    candidates.add(target);
                }
            }
            candidates.sort(Comparator.comparing((Entity target) -> Kind.of(target).priority(priorities))
                .reversed().thenComparingDouble(entity -> {
                var target = entity.get(TransformComponent.class);
                return Math.hypot(target.x() - position.x(), target.y() - position.y());
            }));
            for (var target : candidates) {
                assign(new Order(player, List.of(worker), target), true);
                if (worker.get(Task.class) != null) {
                    targets.remove(target);
                    break;
                }
            }
        }
    }

    private static boolean stillAssigned(Entity unit, Task task) {
        var owner = unit.get(OwnerComponent.class);
        if (!WorkComponent.isEnabled(unit) || owner == null) return false;
        if (task.kind() != Kind.MINE) {
            var bed = task.target().get(GardenBedComponent.class);
            return bed != null && owner.playerId().equals(bed.orderedBy())
                && task.priority(PrioritiesComponent.of(unit)) != Priority.OFF;
        }
        var mineable = task.target().get(MineableComponent.class);
        return mineable != null && owner.playerId().equals(mineable.orderedBy());
    }

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        if (!(delta > 0) || !Float.isFinite(delta)) return;
        assignmentDelay -= delta;
        if (assignmentDelay <= 0) {
            assignMarkedTargets(entities);
            assignmentDelay = 0.5f;
        }
        for (var unit : entities) {
            var bed = unit.get(GardenBedComponent.class);
            if (bed != null && bed.crop() != null) Planting.grow(unit, bed, context.clock().elapsedSeconds());
            var task = unit.get(Task.class);
            if (task == null) continue;
            var movement = unit.get(MovementComponent.class);
            var position = unit.get(TransformComponent.class);
            var garden = task.target().get(GardenBedComponent.class);
            var seed = task.kind() == Kind.PLANT ? Planting.seed(unit, garden) : null;
            if (movement == null || position == null || !task.cell().equals(targetCell(task.target()))
                    || Kind.of(task.target()) != task.kind()
                    || (task.automatic() && !stillAssigned(unit, task))
                    || task.kind() == Kind.PLANT && seed == null
                    || task.kind() == Kind.MINE && !isPickaxe(EquipmentComponent.inHands(unit))) {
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
            if (task.kind() == Kind.HARVEST) {
                harvesters.add(unit);
            } else if (task.kind() == Kind.PLANT) {
                Planting.plant(unit, seed, task.target(), garden, context.clock().elapsedSeconds());
                unit.remove(Task.class);
            } else {
                unit.add(new Task(task.target(), task.cell(), task.destination(), task.elapsed() + delta, task.automatic(), task.kind()));
            }
        }
        for (var unit : harvesters) {
            Planting.harvest(context, inventory, unit, unit.get(Task.class).target());
            unit.remove(Task.class);
        }
        harvesters.clear();
    }

    @Override
    public void dispose() {
        orders.close();
    }
}
