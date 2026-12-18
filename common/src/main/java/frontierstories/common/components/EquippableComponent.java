package frontierstories.common.components;

import frontierstories.common.components.EquipmentComponent.Slot;
import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.List;
import java.util.function.Consumer;

public record EquippableComponent(Slot slot) implements Component {
    public EquippableComponent {
        if (slot == null) throw new IllegalArgumentException("editor.invalidEquipment");
    }

    public static boolean fits(Entity item, Slot slot) {
        var equipment = item.get(EquippableComponent.class);
        return equipment != null && equipment.slot() == slot && item.get(ItemComponent.class) != null;
    }

    static Consumer<Entity> define(ComponentForm form, EquippableComponent initial) {
        var slot = form.select("slot", initial == null ? Slot.HANDS : initial.slot(), List.of(Slot.values()), Slot::name);
        return entity -> entity.add(new EquippableComponent(slot.value()));
    }
}
