package frontierstories.client.audio;

import com.badlogic.gdx.utils.Disposable;
import frontierstories.client.audio.background.BackgroundMusic;
import frontierstories.client.audio.background.MusicPlaylist;
import frontierstories.client.config.AudioSettings;

public class AudioService implements Disposable {
    private static final AudioService INSTANCE = new AudioService();

    private BackgroundMusic music;

    private AudioService() {
    }

    public static AudioService getInstance() {
        return INSTANCE;
    }

    public void start() {
        if (music != null) {
            return;
        }

        var settings = new AudioSettings();
        if (settings.enabled()) {
            music = new BackgroundMusic(MusicPlaylist.load(), settings.musicGain());
        }
    }

    @Override
    public void dispose() {
        if (music != null) {
            music.dispose();
            music = null;
        }
    }
}
