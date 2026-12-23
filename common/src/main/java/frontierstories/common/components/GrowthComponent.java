package frontierstories.common.components;

import frontierstories.common.Identifier;
import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public record GrowthComponent(List<Identifier> stages, float secondsPerStage, Identifier harvestSprite,
        Identifier harvestItem, int harvestCount, List<String> blacklist) implements Component {
    public GrowthComponent {
        stages = List.copyOf(stages);
        blacklist = List.copyOf(blacklist);
        if (stages.isEmpty() || harvestSprite == null) throw new IllegalArgumentException("editor.emptySprite");
        if (harvestItem == null || harvestCount < 1 || !Float.isFinite(secondsPerStage) || secondsPerStage <= 0) {
            throw new IllegalArgumentException("editor.invalidNumber");
        }
    }

    public boolean canPlantOn(GardenBedComponent bed) {
        return bed != null && bed.crop() == null && !blacklist.contains(bed.type());
    }

    static Consumer<Entity> define(ComponentForm form, GrowthComponent initial) {
        var stages = form.text("stages", initial == null ? "" : initial.stages.stream()
            .map(Identifier::toString).collect(Collectors.joining(", ")));
        var seconds = form.number("secondsPerStage", initial == null ? 60 : initial.secondsPerStage);
        var sprite = form.optionalId("harvestSprite", initial == null ? null : initial.harvestSprite,
            form.context().sprites());
        var item = form.optionalId("harvestItem", initial == null ? null : initial.harvestItem,
            form.context().prototypes().itemIds());
        var count = form.number("harvestCount", initial == null ? 1 : initial.harvestCount);
        var blacklist = form.text("blacklist", initial == null ? "" : String.join(", ", initial.blacklist));
        return entity -> {
            float amount = count.value();
            if (amount >= Integer.MAX_VALUE || amount != (int) amount) {
                throw new IllegalArgumentException("editor.invalidNumber");
            }
            var sprites = Arrays.stream(stages.value().split(",")).map(String::strip).map(Identifier::parse).toList();
            List<String> types = blacklist.value().isEmpty() ? List.of()
                : Arrays.stream(blacklist.value().split(",", -1)).map(String::strip).toList();
            if (initial != null && blacklist.initial().equals(blacklist.value())) types = initial.blacklist;
            entity.add(new GrowthComponent(sprites, seconds.value(), sprite.value(), item.value(), (int) amount, types));
        };
    }
}
