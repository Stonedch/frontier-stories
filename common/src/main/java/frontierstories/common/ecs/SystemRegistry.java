package frontierstories.common.ecs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class SystemRegistry<S extends System> {
    private List<S> systems = new ArrayList<>();
    private List<S> view = Collections.unmodifiableList(systems);

    public void addSystem(S system) {
        systems.add(Objects.requireNonNull(system, "system"));
    }

    public List<S> systems() {
        return view;
    }

    public void clear() {
        systems.clear();
    }
}
