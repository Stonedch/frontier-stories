package com.stonedch.frontierstories.ui.components;

import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.features.time.GameClock;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.ui.kit.UiStyle;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class GameTime extends Table {
    private final UiStyle ui;
    private final Localization translations;
    private final GameClock clock;
    private final UiLabel date;
    private final List<UiButton> buttons = new ArrayList<>();
    private long displayedHour = -1;
    private String language;

    public GameTime(UiStyle ui, Localization translations, GameClock clock) {
        this.ui = ui;
        this.translations = translations;
        this.clock = clock;
        setTouchable(Touchable.childrenOnly);

        var font = ui.fonts().primary();
        var palette = ui.palette();
        date = new UiLabel("", font, palette.text);
        date.setAlignment(Align.center);
        date.setFontScale(0.72f);
        date.setTouchable(Touchable.disabled);
        add(date).growX().padBottom(2f).row();

        var speeds = new Table();
        speeds.defaults().uniformX().growX().height(26f).space(2f);
        for (float multiplier : clock.speeds()) {
            var button = new UiButton(ui, speedLabel(multiplier));
            button.pad(0f, 3f, 0f, 3f);
            button.getLabel().setAlignment(Align.center);
            button.getLabel().setFontScale(0.67f);
            var style = button.getStyle();
            style.checked = style.down;
            style.checkedOver = style.checked;
            style.checkedFontColor = style.downFontColor;
            style.checkedOverFontColor = style.checkedFontColor;
            button.setProgrammaticChangeEvents(false);
            button.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    clock.setSpeed(multiplier);
                }
            });
            buttons.add(button);
            speeds.add(button);
        }
        add(speeds).growX();
    }

    public void refresh(boolean menuOpen) {
        var localization = translations;
        long hour = clock.elapsedHours();
        if (hour != displayedHour || !localization.language().equals(language)) {
            displayedHour = hour;
            language = localization.language();
            var current = clock.date();
            date.setText(String.format(Locale.ROOT, localization.get("calendar.date"), current.year(),
                localization.get(current.season()), current.day(), current.hour()));
        }
        float speed = menuOpen ? 0f : clock.speed();
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).setChecked(clock.speeds().get(i) == speed);
        }
    }

    private static String speedLabel(float speed) {
        if (speed == 0f) {
            return "||";
        }
        String value = Float.toString(speed);
        return (value.endsWith(".0") ? value.substring(0, value.length() - 2) : value) + "x";
    }
}
