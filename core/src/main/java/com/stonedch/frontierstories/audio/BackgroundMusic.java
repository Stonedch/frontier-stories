package com.stonedch.frontierstories.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.stonedch.frontierstories.config.audio.AudioSettings;

import java.util.Locale;

public final class BackgroundMusic implements Disposable {
    private final AudioSettings settings;
    private final Array<Track> tracks = Array.with(
        new Track("constellations", 152),
        new Track("drifting", 152),
        new Track("starlight", 247),
        new Track("sector_11", 202),
        new Track("tintin_on_the_moon", 232),
        new Track("singuloose", 150),
        new Track("phoron_will_make_us_rich", 134),
        new Track("no_decision", 259));
    private Music player;
    private int trackIndex;
    private String trackTitle = "";
    private float appliedGain = -1f;

    public BackgroundMusic(AudioSettings settings) {
        this.settings = settings;
        tracks.shuffle();
        loadTrack(true);
    }

    public void updateVolume() {
        float gain = settings.trackGain * settings.current().musicGain();
        if (player != null && gain != appliedGain) {
            player.setVolume(gain);
            appliedGain = gain;
        }
    }

    public String trackTitle() {
        return trackTitle;
    }

    public int durationSeconds() {
        return player == null ? 0 : tracks.get(trackIndex).durationSeconds();
    }

    public int elapsedSeconds() {
        return player == null ? 0 : Math.min((int) player.getPosition(), durationSeconds());
    }

    public boolean isPlaying() {
        return player != null && player.isPlaying();
    }

    public void togglePlayback() {
        if (player != null) {
            if (player.isPlaying()) {
                player.pause();
            } else {
                player.play();
            }
        }
    }

    public void skip(int direction) {
        if (player != null) {
            advance(direction, player.isPlaying());
        }
    }

    private void advance(int direction, boolean play) {
        trackIndex = Math.floorMod(trackIndex + direction, tracks.size);
        loadTrack(play);
    }

    private void loadTrack(boolean play) {
        dispose();
        String track = tracks.get(trackIndex).fileName();
        try {
            player = Gdx.audio.newMusic(Gdx.files.classpath("audio/music/" + track + ".ogg"));
            String title = track.replace('_', ' ');
            trackTitle = title.substring(0, 1).toUpperCase(Locale.ROOT) + title.substring(1);
            updateVolume();
            player.setOnCompletionListener(finished -> Gdx.app.postRunnable(() -> {
                if (player == finished) {
                    advance(1, true);
                }
            }));
            if (play) {
                player.play();
            }
        } catch (RuntimeException exception) {
            dispose();
            Gdx.app.error("BackgroundMusic", "Could not play " + track, exception);
        }
    }

    @Override
    public void dispose() {
        if (player != null) {
            player.dispose();
            player = null;
            trackTitle = "";
            appliedGain = -1f;
        }
    }

    private record Track(String fileName, int durationSeconds) {
    }
}
