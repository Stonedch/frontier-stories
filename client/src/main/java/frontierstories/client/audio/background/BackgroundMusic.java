package frontierstories.client.audio.background;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;

import java.util.List;

public class BackgroundMusic implements Disposable {
    private final Array<MusicPlaylist.Track> tracks;
    private final float gain;
    private Music player;
    private int trackIndex;

    public BackgroundMusic(List<MusicPlaylist.Track> playlist, float gain) {
        this.gain = gain;
        tracks = Array.with(playlist.toArray(MusicPlaylist.Track[]::new));
        tracks.shuffle();
        if (!tracks.isEmpty()) {
            playTrack();
        }
    }

    private void playTrack() {
        dispose();
        var track = tracks.get(trackIndex);
        try {
            player = Gdx.audio.newMusic(Gdx.files.classpath(track.path()));
            player.setVolume(gain);
            player.setOnCompletionListener(finished -> Gdx.app.postRunnable(() -> {
                if (player == finished) {
                    trackIndex = (trackIndex + 1) % tracks.size;
                    playTrack();
                }
            }));
            player.play();
        } catch (RuntimeException exception) {
            dispose();
            Gdx.app.error("BackgroundMusic", "Could not play " + track.title() + " (" + track.path() + ")", exception);
        }
    }

    @Override
    public void dispose() {
        if (player != null) {
            player.dispose();
            player = null;
        }
    }
}
