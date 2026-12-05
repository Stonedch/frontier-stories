package frontierstories.common.ecs;

@FunctionalInterface
public interface System {
    void update(Iterable<Entity> entities, float delta);

    default void dispose() {
    }
}
