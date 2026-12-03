package frontierstories.client.screen;

import com.badlogic.gdx.utils.ScreenUtils;

public class GameScreen extends Screen {
    @Override
    public void render(float delta) {
        super.render(delta);
        ScreenUtils.clear(0f, 0f, 0f, 1f);
    }
}
