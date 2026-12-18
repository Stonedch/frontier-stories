package frontierstories.common.ecs;

import frontierstories.common.Identifier;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class Entity {
    private final Identifier prototypeId;

    private final Map<Class<? extends Component>, Component> components = new LinkedHashMap<>();

    Entity(Identifier prototypeId) {
        this.prototypeId = prototypeId;
    }

    public Identifier prototypeId() { return prototypeId; }

    public Entity add(Component component) {
        Objects.requireNonNull(component, "component");
        components.put(component.getClass(), component);
        return this;
    }

    public void remove(Class<? extends Component> type) {
        components.remove(type);
    }

    public <T extends Component> T get(Class<T> type) {
        return type.cast(components.get(Objects.requireNonNull(type, "type")));
    }
}
