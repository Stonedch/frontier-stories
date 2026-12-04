package frontierstories.client;

import com.badlogic.gdx.Game;
import frontierstories.client.audio.AudioService;
import frontierstories.client.screen.SingleplayerScreen;

public class FrontierStories extends Game {
    @Override
    public void create() {
        AudioService.getInstance().start();
        setScreen(new SingleplayerScreen());
    }

    @Override
    public void dispose() {
        var current = getScreen();
        try {
            if (current != null) {
                setScreen(null);
                current.dispose();
            }
        } finally {
            AudioService.getInstance().dispose();
        }
    }
}
