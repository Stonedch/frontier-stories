package frontierstories.common.event;

import frontierstories.common.event.EventRegistry.Subscription;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.Queue;
import java.util.function.Consumer;

public class EventBus {
    private Queue<Object> pending = new ArrayDeque<>();
    private EventRegistry registry = new EventRegistry();
    private boolean dispatching;

    public <E> Subscription subscribe(Class<E> type, Consumer<? super E> handler) {
        return registry.subscribe(type, handler);
    }

    public void publish(Object event) {
        pending.add(Objects.requireNonNull(event, "event"));
    }

    public void dispatch() {
        if (dispatching) {
            throw new IllegalStateException("Events are already being dispatched");
        }

        dispatching = true;
        var batch = pending;
        try {
            for (int remaining = batch.size(); remaining > 0 && !batch.isEmpty(); remaining--) {
                var event = batch.remove();
                for (var listener : registry.listenersFor(event.getClass())) {
                    listener.accept(event);
                }
            }
        } finally {
            dispatching = false;
        }
    }

    public void clear() {
        pending.clear();
        if (dispatching) {
            pending = new ArrayDeque<>();
        }
        registry.clear();
    }
}
