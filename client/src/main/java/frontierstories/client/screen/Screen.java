package frontierstories.client.screen;

import com.badlogic.gdx.ScreenAdapter;
import frontierstories.common.session.GameSession;

public abstract class Screen extends ScreenAdapter {
    private GameSession session;

    @Override
    public void show() {
        if (session == null) {
            session = new GameSession();
        }
    }

    @Override
    public void render(float delta) {
        if (session != null) {
            session.update(delta);
        }
    }

    @Override
    public void dispose() {
        if (session != null) {
            var current = session;
            session = null;
            current.close();
        }
    }
}
