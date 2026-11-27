package com.stonedch.frontierstories.ui.window;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.data.prototype.StorytellerPrototype;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;

import java.util.ArrayList;
import java.util.List;

public final class StorytellerWindow extends FloatingWindow {
    private final ScrollPane optionsPane;
    private final UiButton cancel;
    private final List<Option> options = new ArrayList<>();

    public StorytellerWindow(List<StorytellerPrototype> storytellers) {
        super("");
        setModal(true);

        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        var drawables = UiDrawables.getInstance();
        var rows = new Table();
        rows.top();
        var group = new ButtonGroup<UiButton>();
        for (var storyteller : storytellers) {
            var name = new UiButton("", font, palette, drawables);
            var style = name.getStyle();
            style.checked = style.down;
            style.checkedFontColor = style.downFontColor;
            name.setDisabled(!storyteller.enabled());
            if (storyteller.enabled()) {
                group.add(name);
                if (storyteller.defaultSelection()) {
                    name.setChecked(true);
                }
            }
            rows.add(name).growX().height(36f).row();

            var description = new UiLabel("", font, palette.mutedText);
            description.setWrap(true);
            rows.add(description).growX().pad(4f, 16f, 12f, 16f).row();
            options.add(new Option(storyteller, name, description));
        }

        optionsPane = verticalScrollPane(rows);
        getContentTable().add(optionsPane).grow().minSize(320f, 410f).prefWidth(560f).row();
        cancel = new UiButton("", font, palette, drawables);
        cancel.padRight(16f);
        cancel.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                requestClose();
            }
        });
        getContentTable().add(cancel).right().height(36f).padTop(10f);
    }

    @Override
    public void open(Stage stage) {
        super.open(stage);
        stage.setScrollFocus(optionsPane);
    }

    @Override
    protected void updateLanguage() {
        var localization = Localization.getInstance();
        getTitleLabel().setText(localization.get("storyteller.choose"));
        for (var option : options) {
            option.name().setText(localization.get(option.storyteller().name()));
            option.description().setText(localization.get(option.storyteller().description()));
        }
        cancel.setText(localization.get("ui.cancel"));
    }

    private record Option(StorytellerPrototype storyteller, UiButton name, UiLabel description) {}
}
