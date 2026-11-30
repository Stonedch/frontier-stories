package com.stonedch.frontierstories.ui.components;

import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.data.GameClock;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class GameTimeHud extends Table {
    private static final float WIDTH = 260f;
    private static final float MARGIN = 12f;

    private final GameClock clock;
    private final UiLabel date;
    private final List<UiButton> buttons = new ArrayList<>();
    private final float panelWidth;
    private long displayedHour = -1;
    private String language;

    public GameTimeHud(GameClock clock) {
        this.clock = clock;
        setFillParent(true);
        setTouchable(Touchable.childrenOnly);
        top().right().pad(MARGIN);

        var font = UiFonts.getInstance().primary();
        var palette = SettingsLoader.getInstance().palette;
        date = new UiLabel("", font, palette.text);
        date.setAlignment(Align.center);
        date.setFontScale(0.72f);
        date.setTouchable(Touchable.disabled);
        var dateCell = add(date).padBottom(2f);
        dateCell.row();

        var speeds = new Table();
        speeds.defaults().uniformX().growX().height(26f).space(2f);
        for (float multiplier : clock.speeds()) {
            var button = new UiButton(speedLabel(multiplier), font, palette, UiDrawables.getInstance());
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
        panelWidth = Math.max(WIDTH, speeds.getPrefWidth());
        dateCell.width(panelWidth);
        add(speeds).width(panelWidth);
    }

    public void addMusicPlayer(MusicPlayer player) {
        row();
        add(player).width(panelWidth).padTop(12f);
    }

    public float reservedWidth() {
        return panelWidth + MARGIN;
    }

    public void refresh(boolean menuOpen) {
        var localization = Localization.getInstance();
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
