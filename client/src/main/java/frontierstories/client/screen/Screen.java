package frontierstories.client.screen;

import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import frontierstories.client.config.DisplaySettings;

public abstract class Screen extends ScreenAdapter {
    private final ExtendViewport viewport;

    protected Screen() {
        var settings = new DisplaySettings();
        var camera = new OrthographicCamera();
        camera.setToOrtho(true, settings.viewportWidth(), settings.viewportHeight());
        viewport = new ExtendViewport(settings.viewportWidth(), settings.viewportHeight(), camera);
    }

    protected Viewport viewport() {
        return viewport;
    }

    @Override
    public void resize(int width, int height) {
        if (width > 0 && height > 0) {
            viewport.update(width, height, true);
        }
    }

    @Override
    public void render(float delta) {
        viewport.apply();
        ScreenUtils.clear(0f, 0f, 0f, 1f);
    }
}
