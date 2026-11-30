package com.stonedch.frontierstories.ui.components;

import com.stonedch.frontierstories.audio.BackgroundMusic;

public final class CompactMusicPlayer extends MusicPlayer {
    public CompactMusicPlayer(BackgroundMusic music) {
        super(music, false);
        addTrackTitle().padRight(8f);
        addTransportControls();
    }
}
