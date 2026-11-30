package com.stonedch.frontierstories.ui.components;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Tooltip;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.drawable.FramedDrawable;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;

public final class GameBar extends Table {
    private static final float MARGIN = 12f;
    private final UiLabel menuHint;

    public GameBar(Runnable openMenu) {
        setFillParent(true);
        setTouchable(Touchable.childrenOnly);
        bottom().right().pad(MARGIN);

        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        var drawables = UiDrawables.getInstance();
        var menuButton = new UiButton("", font, palette, drawables);
        menuButton.clearChildren();
        menuButton.pad(0f);
        var menuIcon = new Actor() {
            private final Color normal = new Color(palette.text);
            private final Color pressed = new Color(palette.accentText);

            @Override
            public void draw(Batch batch, float parentAlpha) {
                Color color = menuButton.isPressed() ? pressed : normal;
                for (int bar = 0; bar < 3; bar++) {
                    drawables.rectangle(batch, getX(), getY() + bar * 4f, getWidth(), 2f, color, parentAlpha);
                }
            }
        };
        menuIcon.setTouchable(Touchable.disabled);
        menuButton.add(menuIcon).size(14f, 10f);
        menuHint = new UiLabel("", font, palette.text);
        var tooltip = new Tooltip<>(menuHint);
        tooltip.getContainer().background(new FramedDrawable(drawables, palette.surface, palette.border));
        tooltip.getContainer().pad(4f, 8f, 4f, 8f);
        menuButton.addListener(tooltip);
        menuButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                openMenu.run();
            }
        });
        add(menuButton).size(34f);
    }

    public void refreshLanguage() {
        menuHint.setText(Localization.getInstance().get("pause.title") + " (Esc)");
    }
}
