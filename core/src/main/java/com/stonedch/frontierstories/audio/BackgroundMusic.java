package com.stonedch.frontierstories.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.stonedch.frontierstories.config.audio.AudioSettings;

public final class BackgroundMusic implements Disposable {
    private final AudioSettings settings;
    private final Array<String> tracks = Array.with(
        "constellations", "drifting", "starlight", "sector_11", "tintin_on_the_moon",
        "singuloose", "phoron_will_make_us_rich", "no_decision");
    private Music player;
    private int nextTrack;
    private float appliedGain = -1f;

    public BackgroundMusic(AudioSettings settings) {
        this.settings = settings;
        tracks.shuffle();
        playNext();
    }

    public void updateVolume() {
        float gain = settings.trackGain * settings.current().musicGain();
        if (player != null && gain != appliedGain) {
            player.setVolume(gain);
            appliedGain = gain;
        }
    }

    private void playNext() {
        dispose();
        String track = tracks.get(nextTrack);
        nextTrack = (nextTrack + 1) % tracks.size;
        try {
            player = Gdx.audio.newMusic(Gdx.files.classpath("audio/music/" + track + ".ogg"));
            updateVolume();
            player.setOnCompletionListener(finished -> Gdx.app.postRunnable(() -> {
                if (player == finished) {
                    playNext();
                }
            }));
            player.play();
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
            appliedGain = -1f;
        }
    }
}
