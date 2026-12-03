package frontierstories.client;

import com.badlogic.gdx.Game;
import frontierstories.client.screen.GameScreen;

public class FrontierStories extends Game {
    @Override
    public void create() {
        setScreen(new GameScreen());
    }

    @Override
    public void dispose() {
        var current = getScreen();
        if (current != null) {
            setScreen(null);
            current.dispose();
        }
    }
}
