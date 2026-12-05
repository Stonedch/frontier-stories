package frontierstories.client;

import frontierstories.client.audio.AudioService;
import frontierstories.client.screen.Screen;
import frontierstories.client.screen.SingleplayerScreen;

import java.util.Objects;

public class FrontierStories extends com.badlogic.gdx.Game {
    private final AudioService audioService = new AudioService();

    @Override
    public void create() {
        audioService.start();
        showSingleplayer();
    }

    public void showSingleplayer() {
        showScreen(new SingleplayerScreen(audioService));
    }

    public void showScreen(Screen next) {
        Objects.requireNonNull(next, "next");
        var previous = getScreen();
        if (previous == next) {
            return;
        }
        if (previous != null) {
            setScreen(null);
            previous.dispose();
        }
        setScreen(next);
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
            audioService.dispose();
        }
    }
}
