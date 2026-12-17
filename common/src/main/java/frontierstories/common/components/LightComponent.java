package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.function.Consumer;

public record LightComponent(int rgb, float radius, float intensity) implements Component {
    public LightComponent {
        if ((rgb & 0xFF000000) != 0 || !(radius > 0) || !Float.isFinite(radius)
                || !(intensity >= 0) || !Float.isFinite(intensity)) {
            throw new IllegalArgumentException("editor.invalidLight");
        }
    }

    static Consumer<Entity> define(ComponentForm form, LightComponent initial) {
        var rgb = form.color("rgb", initial == null ? 0xFFFFFF : initial.rgb());
        var radius = form.number("radius", initial == null ? 128 : initial.radius());
        var intensity = form.number("intensity", initial == null ? 1 : initial.intensity());
        return entity -> entity.add(new LightComponent(rgb.value(), radius.value(), intensity.value()));
    }
}
