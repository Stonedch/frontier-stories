package com.stonedch.frontierstories.ui.components;

import com.stonedch.frontierstories.audio.BackgroundMusic;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.ui.kit.UiStyle;

public final class CompactMusicPlayer extends MusicPlayer {
    public CompactMusicPlayer(UiStyle ui, Localization translations, BackgroundMusic music) {
        super(ui, translations, music, false);
        addTrackTitle().padRight(8f);
        addTransportControls();
    }
}
