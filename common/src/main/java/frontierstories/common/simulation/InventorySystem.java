package frontierstories.common.simulation;

import frontierstories.common.components.EquipmentComponent;
import frontierstories.common.components.EquippableComponent;
import frontierstories.common.components.InventoryComponent;
import frontierstories.common.components.ItemComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.ecs.EntityRegistry;

import java.util.ArrayList;
import java.util.List;

public final class InventorySystem {
    private static final int REACH = 48;

    private final EntityRegistry entities;

    public InventorySystem(EntityRegistry entities) {
        this.entities = entities;
    }

    private boolean reachable(Entity unit, Entity item) {
        if (unit == item || item.get(ItemComponent.class) == null) return false;
        var origin = unit.get(TransformComponent.class);
        var position = item.get(TransformComponent.class);
        if (origin == null || position == null) return false;
        float dx = origin.x() - position.x();
        float dy = origin.y() - position.y();
        return dx * dx + dy * dy <= REACH * REACH;
    }

    public List<Entity> nearby(Entity unit) {
        var result = new ArrayList<Entity>();
        for (var item : entities.entities()) if (reachable(unit, item)) result.add(item);
        return result;
    }

    public boolean take(Entity unit, Entity item) {
        var inventory = unit.get(InventoryComponent.class);
        if (inventory == null || !entities.contains(unit) || !entities.contains(item) || !reachable(unit, item)) return false;
        if (InventoryComponent.weight(inventory.items()) + EquipmentComponent.weight(unit)
                + item.get(ItemComponent.class).weightGrams() > inventory.capacityGrams()) return false;
        var items = new ArrayList<>(inventory.items());
        items.add(item);
        var next = new InventoryComponent(inventory.capacityGrams(), items);
        entities.removeEntity(item);
        unit.add(next);
        return true;
    }

    public boolean equip(Entity unit, Entity item) {
        var inventory = unit.get(InventoryComponent.class);
        var equipment = unit.get(EquipmentComponent.class);
        if (inventory == null || equipment == null || !entities.contains(unit)
                || !inventory.items().contains(item) || item.get(EquippableComponent.class) == null) {
            return false;
        }
        var slot = item.get(EquippableComponent.class).slot();
        var items = new ArrayList<>(inventory.items());
        items.remove(item);
        if (equipment.item(slot) != null) items.add(equipment.item(slot));
        unit.add(new InventoryComponent(inventory.capacityGrams(), items));
        unit.add(equipment.with(slot, item));
        return true;
    }

    public boolean unequip(Entity unit, EquipmentComponent.Slot slot) {
        var inventory = unit.get(InventoryComponent.class);
        var equipment = unit.get(EquipmentComponent.class);
        var item = equipment == null ? null : equipment.item(slot);
        if (inventory == null || item == null || !entities.contains(unit)) return false;
        var items = new ArrayList<>(inventory.items());
        items.add(item);
        unit.add(new InventoryComponent(inventory.capacityGrams(), items));
        unit.add(equipment.with(slot, null));
        return true;
    }

    public boolean drop(Entity unit, Entity item) {
        var inventory = unit.get(InventoryComponent.class);
        var position = unit.get(TransformComponent.class);
        if (inventory == null || position == null || !entities.contains(unit)) return false;
        var items = new ArrayList<>(inventory.items());
        if (!items.remove(item)) return false;
        var direction = item.get(TransformComponent.class).direction();
        item.add(new TransformComponent(position.x(), position.y(), direction));
        entities.restoreEntity(item);
        unit.add(new InventoryComponent(inventory.capacityGrams(), items));
        return true;
    }
}
