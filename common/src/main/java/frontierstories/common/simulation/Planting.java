package frontierstories.common.simulation;

import frontierstories.common.components.GardenBedComponent;
import frontierstories.common.components.GardenBedComponent.Crop;
import frontierstories.common.components.GrowthComponent;
import frontierstories.common.components.InventoryComponent;
import frontierstories.common.components.SpriteComponent;
import frontierstories.common.components.TransformComponent;
import frontierstories.common.ecs.Entity;

import java.util.ArrayList;

final class Planting {
    static Entity seed(Entity unit, GardenBedComponent bed) {
        var inventory = unit.get(InventoryComponent.class);
        if (inventory == null || bed == null || bed.crop() != null) return null;
        for (var item : inventory.items()) {
            var growth = item.get(GrowthComponent.class);
            if (growth != null && growth.canPlantOn(bed)) return item;
        }
        return null;
    }

    static void plant(Entity unit, Entity seed, Entity target, GardenBedComponent bed, double now) {
        var inventory = unit.get(InventoryComponent.class);
        var items = new ArrayList<>(inventory.items());
        items.remove(seed);
        unit.add(new InventoryComponent(inventory.capacityGrams(), items));
        setCrop(target, bed, new Crop(seed.get(GrowthComponent.class), now, 0));
    }

    static void grow(Entity target, GardenBedComponent bed, double now) {
        var crop = bed.crop();
        var growth = crop.growth();
        int mature = growth.stages().size();
        if (crop.stage() >= mature) return;
        int stage = Math.min(mature, (int) ((now - crop.plantedAt()) / growth.secondsPerStage()));
        if (stage > crop.stage()) setCrop(target, bed, new Crop(growth, crop.plantedAt(), stage));
    }

    static void harvest(SimulationContext context, InventorySystem inventory, Entity unit, Entity target) {
        var bed = target.get(GardenBedComponent.class);
        if (bed == null || !bed.readyToHarvest()) return;
        var growth = bed.crop().growth();
        var position = target.get(TransformComponent.class);
        for (int i = 0; i < growth.harvestCount(); i++) {
            var item = context.prototypes().spawn(growth.harvestItem(), context.entityRegistry(), position.x(), position.y());
            inventory.take(unit, item);
        }
        setCrop(target, bed, null);
    }

    private static void setCrop(Entity target, GardenBedComponent bed, Crop crop) {
        var sprite = target.get(SpriteComponent.class);
        var layers = new ArrayList<SpriteComponent.Layer>();
        if (sprite != null) layers.addAll(sprite.layers());
        if (bed.crop() != null && !layers.isEmpty()) layers.removeLast();
        if (crop != null) {
            var growth = crop.growth();
            var id = crop.stage() == growth.stages().size() ? growth.harvestSprite() : growth.stages().get(crop.stage());
            layers.add(new SpriteComponent.Layer(id));
        }
        target.add(new GardenBedComponent(bed.type(), null, crop));
        target.add(new SpriteComponent(layers));
    }
}
