package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.function.Consumer;

public record ShadowComponent(float width, float length, float opacity, float offsetY) implements Component {
    public ShadowComponent {
        if (!(width > 0 && width <= 128) || !(length > 0 && length <= 128)
                || !(opacity >= 0 && opacity <= 1) || !Float.isFinite(offsetY)) {
            throw new IllegalArgumentException("editor.invalidShadow");
        }
    }

    static Consumer<Entity> define(ComponentForm form, ShadowComponent initial) {
        var start = initial == null ? new ShadowComponent(14, 18, 0.48f, 11) : initial;
        var width = form.number("width", start.width());
        var length = form.number("length", start.length());
        var opacity = form.number("opacity", start.opacity());
        var offset = form.number("offsetY", start.offsetY());
        return entity -> entity.add(new ShadowComponent(width.value(), length.value(), opacity.value(), offset.value()));
    }
}
