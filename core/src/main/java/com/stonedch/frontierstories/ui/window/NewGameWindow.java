package com.stonedch.frontierstories.ui.window;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.data.prototype.NewGameOption;
import com.stonedch.frontierstories.data.prototype.ScenarioPrototype;
import com.stonedch.frontierstories.data.prototype.StorytellerPrototype;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.PrimaryButton;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;

import java.util.ArrayList;
import java.util.List;

public final class NewGameWindow extends FloatingWindow {
    private final Page storytellerPage;
    private final Page scenarioPage;
    private final Cell<ScrollPane> optionsCell;
    private final Cell<UiButton> nextCell;
    private final UiButton back;
    private final UiButton next;
    private Page currentPage;

    public NewGameWindow(List<StorytellerPrototype> storytellers, List<ScenarioPrototype> scenarios) {
        super("");
        setModal(true);

        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        var drawables = UiDrawables.getInstance();
        storytellerPage = createPage("storyteller.choose", storytellers);
        scenarioPage = createPage("scenario.choose", scenarios);
        currentPage = storytellerPage;
        optionsCell = getContentTable().add(storytellerPage.pane()).grow().minSize(320f, 410f).prefWidth(560f);
        getContentTable().row();

        back = new UiButton("", font, palette, drawables);
        back.padRight(16f);
        back.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (currentPage == storytellerPage) {
                    requestClose();
                } else {
                    showPage(storytellerPage);
                }
            }
        });
        next = new PrimaryButton("", font, palette, drawables);
        next.padRight(16f);
        next.setDisabled(storytellerPage.group().getChecked() == null);
        next.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                showPage(scenarioPage);
            }
        });
        var actions = new Table();
        actions.add(back).height(36f);
        nextCell = actions.add(next).height(36f).spaceLeft(8f);
        getContentTable().add(actions).right().padTop(10f);
    }

    private Page createPage(String title, List<? extends NewGameOption> prototypes) {
        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        var drawables = UiDrawables.getInstance();
        var options = new ArrayList<Option>();
        var rows = new Table();
        rows.top();
        var group = new ButtonGroup<UiButton>();
        for (var prototype : prototypes) {
            var name = new UiButton("", font, palette, drawables);
            var style = name.getStyle();
            style.checked = style.down;
            style.checkedFontColor = style.downFontColor;
            name.setDisabled(!prototype.enabled());
            if (prototype.enabled()) {
                group.add(name);
                if (prototype.defaultSelection()) {
                    name.setChecked(true);
                }
            }
            rows.add(name).growX().height(36f).row();

            var description = new UiLabel("", font, palette.mutedText);
            description.setWrap(true);
            rows.add(description).growX().pad(4f, 16f, 12f, 16f).row();
            options.add(new Option(prototype, name, description));
        }

        return new Page(title, verticalScrollPane(rows), group, options);
    }

    @Override
    public void open(Stage stage) {
        if (getStage() == null) {
            showPage(storytellerPage);
        }
        super.open(stage);
        stage.setScrollFocus(currentPage.pane());
    }

    private void showPage(Page page) {
        currentPage = page;
        optionsCell.setActor(page.pane());
        nextCell.setActor(page == storytellerPage ? next : null);
        updateLanguage();
        if (getStage() != null) {
            getStage().setScrollFocus(page.pane());
        }
    }

    @Override
    protected void updateLanguage() {
        var localization = Localization.getInstance();
        getTitleLabel().setText(localization.get(currentPage.title()));
        for (var option : currentPage.options()) {
            option.name().setText(localization.get(option.prototype().name()));
            option.description().setText(localization.get(option.prototype().description()));
        }
        back.setText(localization.get(currentPage == storytellerPage ? "ui.cancel" : "ui.back"));
        next.setText(localization.get("ui.next"));
    }

    private record Page(String title, ScrollPane pane, ButtonGroup<UiButton> group, List<Option> options) {}

    private record Option(NewGameOption prototype, UiButton name, UiLabel description) {}
}
