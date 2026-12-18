package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.List;
import java.util.function.Consumer;

public record InventoryComponent(int capacityGrams, List<Entity> items) implements Component {
    public InventoryComponent {
        items = List.copyOf(items);
        if (capacityGrams <= 0) throw new IllegalArgumentException("editor.invalidWeight");
        if (weight(items) > capacityGrams) throw new IllegalArgumentException("editor.inventoryOverload");
    }

    public static long weight(List<Entity> items) {
        long grams = 0;
        for (var item : items) grams += item.get(ItemComponent.class).weightGrams();
        return grams;
    }

    static Consumer<Entity> define(ComponentForm form, InventoryComponent initial) {
        var capacity = form.number("capacityGrams", initial == null ? 8000 : initial.capacityGrams());
        return entity -> {
            var current = entity.get(InventoryComponent.class);
            var next = new InventoryComponent(ItemComponent.grams(capacity.value()),
                current == null ? List.of() : current.items());
            if (weight(next.items()) + EquipmentComponent.weight(entity) > next.capacityGrams()) {
                throw new IllegalArgumentException("editor.inventoryOverload");
            }
            entity.add(next);
        };
    }

    static void remove(Entity entity, ComponentForm.Context context) {
        if (EquipmentComponent.inHands(entity) != null || !entity.get(InventoryComponent.class).items().isEmpty()) {
            throw new IllegalArgumentException("editor.inventoryNotEmpty");
        }
        entity.remove(InventoryComponent.class);
    }
}
