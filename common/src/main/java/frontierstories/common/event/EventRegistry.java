package frontierstories.common.event;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

public class EventRegistry {
    private Map<Class<?>, List<Consumer<Object>>> listeners = new HashMap<>();

    public <E> Subscription subscribe(Class<E> type, Consumer<? super E> handler) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(handler, "handler");
        Consumer<Object> listener = event -> handler.accept(type.cast(event));
        listeners.computeIfAbsent(type, ignored -> new ArrayList<>()).add(listener);

        return () -> listeners.computeIfPresent(type, (ignored, registered) -> {
            registered.remove(listener);
            return registered.isEmpty() ? null : registered;
        });
    }

    List<Consumer<Object>> listenersFor(Class<?> type) {
        var registered = listeners.get(type);
        return registered == null ? List.of() : List.copyOf(registered);
    }

    void clear() {
        listeners.clear();
    }

    @FunctionalInterface
    public interface Subscription extends AutoCloseable {
        @Override
        void close();
    }
}
