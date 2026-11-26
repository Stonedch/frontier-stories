package com.stonedch.frontierstories.ui.window;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Value;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;

import java.util.HashMap;
import java.util.Map;

public final class LanguagePicker extends FloatingWindow {
    private final ScrollPane optionsPane;
    private final Map<String, UiButton> languageButtons = new HashMap<>();

    public LanguagePicker() {
        super(Localization.getInstance().get("ui.language"));
        var localization = Localization.getInstance();
        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        var drawables = UiDrawables.getInstance();
        var options = new Table();
        options.top().defaults().growX().height(36f).space(6f);
        var group = new ButtonGroup<UiButton>();
        localization.languages().forEach((code, name) -> {
            var option = new UiButton(name, font, palette, drawables);
            option.padRight(16f);
            option.getLabel().setEllipsis(true);
            var style = option.getStyle();
            style.checked = style.down;
            style.checkedFontColor = style.downFontColor;
            group.add(option);
            if (localization.language().equals(code)) {
                option.setChecked(true);
            }
            option.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (option.isChecked() && !localization.language().equals(code)) {
                        localization.selectLanguage(code);
                    }
                }
            });
            languageButtons.put(code, option);
            options.add(option).row();
        });
        optionsPane = new ScrollPane(options);
        optionsPane.setScrollingDisabled(true, false);
        optionsPane.setOverscroll(false, false);
        optionsPane.addListener(new InputListener() {
            private Actor previousScrollFocus;

            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                if (pointer == -1 && (fromActor == null || !fromActor.isDescendantOf(optionsPane))) {
                    var stage = event.getStage();
                    previousScrollFocus = stage.getScrollFocus();
                    stage.setScrollFocus(optionsPane);
                }
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                if (!isModal() && pointer == -1 && (toActor == null || !toActor.isDescendantOf(optionsPane))) {
                    var stage = event.getStage();
                    if (stage.getScrollFocus() == optionsPane) {
                        stage.setScrollFocus(previousScrollFocus != null && previousScrollFocus.getStage() == stage
                            ? previousScrollFocus : null);
                    }
                }
            }
        });
        getContentTable().add(optionsPane).grow().prefWidth(240f).minSize(new Value() {
            @Override
            public float get(Actor context) {
                var stage = getStage();
                float width = options.getPrefWidth();
                return stage == null ? width : Math.min(width, Math.max(0f, stage.getWidth() - getPadX()));
            }
        }, new Value() {
            @Override
            public float get(Actor context) {
                var stage = getStage();
                float height = options.getPrefHeight();
                float chromeHeight = getPadY() + getCell(getContentTable()).getSpaceBottom();
                return stage == null ? height : Math.min(height, Math.max(0f, stage.getHeight() - chromeHeight));
            }
        });
    }

    @Override
    protected void updateLanguage() {
        var localization = Localization.getInstance();
        getTitleLabel().setText(localization.get("ui.language"));
        languageButtons.get(localization.language()).setChecked(true);
    }

    @Override
    public void open(Stage stage) {
        super.open(stage);
        if (isModal()) {
            stage.setScrollFocus(optionsPane);
        }
    }
}
