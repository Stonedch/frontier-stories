package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.function.Consumer;

public record EquipmentComponent(Entity hands) implements Component {
    public enum Slot { HANDS }

    public EquipmentComponent {
        if (hands != null && !EquippableComponent.fits(hands, Slot.HANDS)) {
            throw new IllegalArgumentException("editor.invalidEquipment");
        }
    }

    public static Entity inHands(Entity unit) {
        var equipment = unit.get(EquipmentComponent.class);
        return equipment == null ? null : equipment.hands();
    }

    public static int weight(Entity unit) {
        var item = inHands(unit);
        return item == null ? 0 : item.get(ItemComponent.class).weightGrams();
    }

    static Consumer<Entity> define(ComponentForm form, EquipmentComponent initial) {
        return entity -> {
            if (initial == null) entity.add(new EquipmentComponent(null));
        };
    }

    static void remove(Entity entity, ComponentForm.Context context) {
        if (inHands(entity) != null) throw new IllegalArgumentException("editor.equipmentNotEmpty");
        entity.remove(EquipmentComponent.class);
    }
}
