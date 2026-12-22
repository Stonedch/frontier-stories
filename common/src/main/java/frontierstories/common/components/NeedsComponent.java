package frontierstories.common.components;

import frontierstories.common.config.NeedsSettings;
import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public record NeedsComponent(Map<String, Double> values) implements Component {
    public NeedsComponent {
        var normalized = new HashMap<String, Double>();
        for (var entry : NeedsSettings.NEEDS.entrySet()) {
            double value = values == null ? 0 : values.getOrDefault(entry.getKey(), 0d);
            if (!Double.isFinite(value)) throw new IllegalArgumentException("editor.invalidNumber");
            normalized.put(entry.getKey(), Math.clamp(value, 0, entry.getValue().maximum()));
        }
        values = Map.copyOf(normalized);
    }

    public float statMultiplier() {
        float multiplier = 1;
        for (var entry : values.entrySet()) {
            var threshold = NeedsSettings.NEEDS.get(entry.getKey()).activeThreshold(entry.getValue());
            if (threshold != null) multiplier *= 1 - threshold.statPenaltyPercent() / 100;
        }
        return multiplier;
    }

    public NeedsComponent advance(double hours, boolean lying) {
        Map<String, Double> next = null;
        for (var entry : NeedsSettings.NEEDS.entrySet()) {
            var need = entry.getValue();
            double current = values.get(entry.getKey());
            double value = Math.clamp(current + need.rate(lying) * hours, 0, need.maximum());
            if (value == current) continue;
            if (next == null) next = new HashMap<>(values);
            next.put(entry.getKey(), value);
        }
        return next == null ? this : new NeedsComponent(next);
    }

    static Consumer<Entity> define(ComponentForm form, NeedsComponent initial) {
        var fields = new HashMap<String, ComponentForm.Field<Float>>();
        for (var id : NeedsSettings.NEEDS.keySet()) {
            fields.put(id, form.number(id, initial == null ? 0f : initial.values.get(id).floatValue()));
        }
        return entity -> {
            var current = entity.get(NeedsComponent.class);
            var edited = current == null ? new HashMap<String, Double>() : new HashMap<>(current.values);
            fields.forEach((id, field) -> {
                var value = field.orCurrent(null);
                if (value != null) edited.put(id, value.doubleValue());
            });
            entity.add(new NeedsComponent(edited));
        };
    }
}
