package com.stonedch.frontierstories.ui.components;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Tooltip;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.audio.BackgroundMusic;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.ui.kit.UiStyle;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.drawable.FramedDrawable;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;

import java.util.Locale;

public class MusicPlayer extends Table {
    private final UiStyle ui;
    private final Localization translations;
    private final BackgroundMusic music;
    private final UiLabel track;
    private final UiLabel time;
    private final UiButton previous;
    private final UiButton playback;
    private final UiButton next;
    private final UiLabel previousHint;
    private final UiLabel playbackHint;
    private final UiLabel nextHint;
    private String trackTitle;
    private boolean playing;
    private int elapsedSeconds = -1;
    private int durationSeconds = -1;

    public MusicPlayer(UiStyle ui, Localization translations, BackgroundMusic music) {
        this(ui, translations, music, true);
        addTrackTitle().colspan(4).padBottom(2f).row();
        addTransportControls();
        add(time).expandX().right().padLeft(8f);
    }

    protected MusicPlayer(UiStyle ui, Localization translations, BackgroundMusic music, boolean showTime) {
        this.ui = ui;
        this.translations = translations;
        this.music = music;
        var palette = ui.palette();
        var font = ui.fonts().primary();
        track = new UiLabel("", font, palette.text);
        time = showTime ? new UiLabel("", font, palette.mutedText) : null;
        track.setEllipsis(true);
        previous = button("|<", () -> music.skip(-1));
        playback = button(">", music::togglePlayback);
        next = button(">|", () -> music.skip(1));
        previousHint = addHint(previous);
        playbackHint = addHint(playback);
        nextHint = addHint(next);

        refreshPlayback();
        refreshLanguage();
    }

    protected final Cell<UiLabel> addTrackTitle() {
        return add(track).growX().minWidth(0f).prefWidth(0f).height(18f);
    }

    protected final void addTransportControls() {
        add(previous).size(26f, 24f).spaceRight(2f);
        add(playback).size(26f, 24f).spaceRight(2f);
        add(next).size(26f, 24f);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        refreshPlayback();
    }

    public final void refreshLanguage() {
        var localization = translations;
        previousHint.setText(localization.get("player.previous"));
        nextHint.setText(localization.get("player.next"));
        refreshLabels();
    }

    private void refreshPlayback() {
        if (time != null) {
            refreshTime();
        }
        String title = music.trackTitle();
        boolean isPlaying = music.isPlaying();
        if (title.equals(trackTitle) && isPlaying == playing) {
            return;
        }
        trackTitle = title;
        playing = isPlaying;
        boolean unavailable = trackTitle.isEmpty();
        previous.setDisabled(unavailable);
        playback.setDisabled(unavailable);
        next.setDisabled(unavailable);
        playback.setText(playing ? "||" : ">");
        refreshLabels();
    }

    private void refreshTime() {
        int elapsed = music.elapsedSeconds();
        int duration = music.durationSeconds();
        if (elapsed != elapsedSeconds || duration != durationSeconds) {
            elapsedSeconds = elapsed;
            durationSeconds = duration;
            time.setText(duration == 0 ? "" : String.format(Locale.ROOT, "%02d:%02d/%02d:%02d",
                elapsed / 60, elapsed % 60, duration / 60, duration % 60));
        }
    }

    private void refreshLabels() {
        var localization = translations;
        track.setText(trackTitle.isEmpty() ? localization.get("player.unavailable") : trackTitle);
        playbackHint.setText(localization.get(playing ? "player.pause" : "player.play"));
    }

    private UiButton button(String icon, Runnable action) {
        var palette = ui.palette();
        var button = new UiButton(ui, icon);
        var style = button.getStyle();
        style.up = null;
        style.over = null;
        style.down = null;
        style.disabled = null;
        style.fontColor = new Color(palette.mutedText);
        style.overFontColor = new Color(palette.text);
        style.downFontColor = new Color(palette.accent);
        style.disabledFontColor = new Color(palette.tint(palette.mutedText, palette.background, 0.55f));
        button.setStyle(style);
        button.pad(0f);
        button.getLabel().setAlignment(Align.center);
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
            }
        });
        return button;
    }

    private UiLabel addHint(UiButton button) {
        var palette = ui.palette();
        var drawables = ui.drawables();
        var label = new UiLabel("", ui.fonts().primary(), palette.text);
        var hint = new Tooltip<>(label);
        hint.getContainer().background(new FramedDrawable(drawables, palette.surface, palette.border));
        hint.getContainer().pad(4f, 8f, 4f, 8f);
        button.addListener(hint);
        return label;
    }
}
