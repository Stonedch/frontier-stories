package com.stonedch.frontierstories.ui.components;

import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.stonedch.frontierstories.audio.BackgroundMusic;
import com.stonedch.frontierstories.camera.CameraController;
import com.stonedch.frontierstories.features.squad.Squad;
import com.stonedch.frontierstories.features.time.GameClock;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.ui.kit.UiStyle;

public final class Hud extends Table {
    private static final float MIN_WIDTH = 260f;
    private static final float MARGIN = 12f;
    private static final float COMPONENT_GAP = 12f;
    private static final float MINIMAP_HEIGHT = 144f;

    private final GameTime time;
    private final CompactMusicPlayer player;
    private final float panelWidth;

    public Hud(UiStyle ui, Localization translations, GameClock clock, Squad squad, CameraController camera,
               Viewport viewport, BackgroundMusic music) {
        time = new GameTime(ui, translations, clock);
        var minimap = new Minimap(ui, squad, camera, viewport);
        player = music == null ? null : new CompactMusicPlayer(ui, translations, music);
        panelWidth = Math.max(MIN_WIDTH, time.getPrefWidth());
        setFillParent(true);
        setTouchable(Touchable.childrenOnly);
        top().right().pad(MARGIN);

        add(time).width(panelWidth).row();
        add(minimap).width(panelWidth).height(MINIMAP_HEIGHT).padTop(COMPONENT_GAP);
        if (player != null) {
            row();
            add(player).width(panelWidth).padTop(COMPONENT_GAP);
        }
    }

    public float reservedWidth() {
        return panelWidth + MARGIN;
    }

    public void refresh(boolean menuOpen) {
        time.refresh(menuOpen);
    }

    public void refreshLanguage() {
        if (player != null) {
            player.refreshLanguage();
        }
    }
}
