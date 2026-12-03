package com.stonedch.frontierstories.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Disposable;
import com.stonedch.frontierstories.config.audio.AudioSettings;

public final class UserInterfaceAudio implements Disposable {
    private final AudioSettings settings;
    private final Sound click;
    private final Sound hover;

    public UserInterfaceAudio(AudioSettings settings) {
        this.settings = settings;
        click = load("click");
        hover = load("hover");
    }

    public void bind(Button button) {
        button.addCaptureListener(new ClickListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int mouseButton) {
                return !button.isDisabled() && super.touchDown(event, x, y, pointer, mouseButton);
            }

            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                super.enter(event, x, y, pointer, fromActor);
                if (pointer == -1 && !button.isDisabled()
                    && (fromActor == null || !fromActor.isDescendantOf(button))) {
                    play(hover, 0.25f);
                }
            }

            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (!button.isDisabled()) {
                    play(click, 1f);
                }
            }
        });
    }

    private static Sound load(String name) {
        String path = "audio/ui/" + name + ".ogg";
        try {
            return Gdx.audio.newSound(Gdx.files.classpath(path));
        } catch (RuntimeException exception) {
            Gdx.app.error("UserInterfaceAudio", "Could not load " + path, exception);
            return null;
        }
    }

    private void play(Sound sound, float gain) {
        float volume = settings.current().uiGain();
        if (sound != null && volume > 0f) {
            sound.stop();
            sound.play(gain * volume);
        }
    }

    @Override
    public void dispose() {
        if (click != null) {
            click.dispose();
        }
        if (hover != null) {
            hover.dispose();
        }
    }
}
