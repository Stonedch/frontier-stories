package frontierstories.client.screen;

import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import frontierstories.client.config.DisplaySettings;
import frontierstories.common.event.EventBus;

public abstract class Screen extends ScreenAdapter {
    private final ExtendViewport viewport;
    private EventBus events = new EventBus();

    protected Screen() {
        var settings = new DisplaySettings();
        var camera = new OrthographicCamera();
        camera.setToOrtho(true, settings.viewportWidth(), settings.viewportHeight());
        viewport = new ExtendViewport(settings.viewportWidth(), settings.viewportHeight(), camera);
    }

    protected Viewport viewport() {
        return viewport;
    }

    protected EventBus events() {
        return events;
    }

    @Override
    public void resize(int width, int height) {
        if (width > 0 && height > 0) {
            viewport.update(width, height, true);
        }
    }

    @Override
    public void render(float delta) {
        events.dispatch();
        viewport.apply();
    }

    @Override
    public void dispose() {
        events.clear();
    }
}
