package frontierstories.client.screen;

import com.badlogic.gdx.ScreenAdapter;
import frontierstories.common.event.EventBus;

public abstract class Screen extends ScreenAdapter {
    private EventBus events = new EventBus();

    protected EventBus events() {
        return events;
    }

    @Override
    public void render(float delta) {
        events.dispatch();
    }

    @Override
    public void dispose() {
        events.clear();
    }
}
