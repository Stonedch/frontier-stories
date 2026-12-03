package frontierstories.common.session;

import frontierstories.common.ecs.World;

public class GameSession implements AutoCloseable {
    private World world = new World();

    public void update(float delta) {
        world.update(delta);
    }

    @Override
    public void close() {
        world.clear();
    }
}
