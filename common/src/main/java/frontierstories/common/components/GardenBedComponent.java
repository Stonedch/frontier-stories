package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.UUID;
import java.util.function.Consumer;

public record GardenBedComponent(String type, UUID orderedBy, Crop crop) implements Component {
    public record Crop(GrowthComponent growth, double plantedAt, int stage) { }

    public GardenBedComponent {
        type = type == null ? "" : type.strip();
    }

    public GardenBedComponent() {
        this("");
    }

    public GardenBedComponent(String type) {
        this(type, null, null);
    }

    public boolean readyToHarvest() {
        return crop != null && crop.stage() >= crop.growth().stages().size();
    }

    public GardenBedComponent withOrder(UUID player) {
        return new GardenBedComponent(type, player, crop);
    }

    static Consumer<Entity> define(ComponentForm form, GardenBedComponent initial) {
        var type = form.text("type", initial == null ? "" : initial.type());
        return entity -> {
            var current = entity.get(GardenBedComponent.class);
            entity.add(current == null ? new GardenBedComponent(type.value())
                : new GardenBedComponent(type.value(), current.orderedBy(), current.crop()));
        };
    }
}
