package com.stonedch.frontierstories.ui.window;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.DangerButton;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;

public final class QuitWindow extends FloatingWindow {
    public QuitWindow() {
        super(Localization.getInstance().get("menu.quit"));
        setModal(true);

        var localization = Localization.getInstance();
        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        var drawables = UiDrawables.getInstance();
        var cancel = new UiButton(localization.get("ui.cancel"), font, palette, drawables);
        var confirm = new DangerButton(localization.get("menu.quitConfirm"), font, palette, drawables);
        cancel.pad(0f, 18f, 0f, 18f);
        confirm.pad(0f, 18f, 0f, 18f);
        cancel.getLabel().setAlignment(Align.center);
        confirm.getLabel().setAlignment(Align.center);

        cancel.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                hide(null);
            }
        });
        confirm.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Gdx.app.exit();
            }
        });

        var prompt = new Label(localization.get("menu.quitPrompt"), new Label.LabelStyle(font, new Color(palette.text)));
        var content = getContentTable();
        content.add(prompt).growX().padBottom(18f).row();
        content.add(cancel).growX().height(38f).padBottom(8f).row();
        content.add(confirm).growX().height(38f);
    }
}
