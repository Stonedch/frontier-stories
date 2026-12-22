package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.function.Consumer;

public record EquipmentComponent(Entity hands, Entity feet, Entity uniform, Entity gloves, Entity head,
                                 Entity outerClothing) implements Component {
    public enum Slot { HANDS, FEET, UNIFORM, GLOVES, HEAD, OUTER_CLOTHING }

    public EquipmentComponent {
        if (hands != null && !EquippableComponent.fits(hands, Slot.HANDS)
                || feet != null && !EquippableComponent.fits(feet, Slot.FEET)
                || uniform != null && !EquippableComponent.fits(uniform, Slot.UNIFORM)
                || gloves != null && !EquippableComponent.fits(gloves, Slot.GLOVES)
                || head != null && !EquippableComponent.fits(head, Slot.HEAD)
                || outerClothing != null && !EquippableComponent.fits(outerClothing, Slot.OUTER_CLOTHING)) {
            throw new IllegalArgumentException("editor.invalidEquipment");
        }
    }

    public static Entity inHands(Entity unit) {
        var equipment = unit.get(EquipmentComponent.class);
        return equipment == null ? null : equipment.hands();
    }

    public Entity item(Slot slot) {
        return switch (slot) {
            case HANDS -> hands;
            case FEET -> feet;
            case UNIFORM -> uniform;
            case GLOVES -> gloves;
            case HEAD -> head;
            case OUTER_CLOTHING -> outerClothing;
        };
    }

    public EquipmentComponent with(Slot slot, Entity item) {
        return switch (slot) {
            case HANDS -> new EquipmentComponent(item, feet, uniform, gloves, head, outerClothing);
            case FEET -> new EquipmentComponent(hands, item, uniform, gloves, head, outerClothing);
            case UNIFORM -> new EquipmentComponent(hands, feet, item, gloves, head, outerClothing);
            case GLOVES -> new EquipmentComponent(hands, feet, uniform, item, head, outerClothing);
            case HEAD -> new EquipmentComponent(hands, feet, uniform, gloves, item, outerClothing);
            case OUTER_CLOTHING -> new EquipmentComponent(hands, feet, uniform, gloves, head, item);
        };
    }

    public static long weight(Entity unit) {
        var equipment = unit.get(EquipmentComponent.class);
        if (equipment == null) return 0;
        long grams = 0;
        for (var slot : Slot.values()) {
            var item = equipment.item(slot);
            if (item != null) grams += item.get(ItemComponent.class).weightGrams();
        }
        return grams;
    }

    static Consumer<Entity> define(ComponentForm form, EquipmentComponent initial) {
        return entity -> {
            if (initial == null) entity.add(new EquipmentComponent(null, null, null, null, null, null));
        };
    }

    static void remove(Entity entity, ComponentForm.Context context) {
        if (weight(entity) != 0) throw new IllegalArgumentException("editor.equipmentNotEmpty");
        entity.remove(EquipmentComponent.class);
    }
}
