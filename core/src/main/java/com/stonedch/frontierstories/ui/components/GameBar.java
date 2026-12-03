package com.stonedch.frontierstories.ui.components;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Tooltip;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.stonedch.frontierstories.features.squad.Squad;
import com.stonedch.frontierstories.features.unit.Unit;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.ui.kit.UiStyle;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.drawable.FramedDrawable;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;
import com.stonedch.frontierstories.ui.window.UnitCard;
import com.stonedch.frontierstories.ui.window.UnitStatsWindow;

import java.util.function.Consumer;

public final class GameBar extends Table {
    private final UiStyle ui;
    private final Localization translations;
    private static final float MARGIN = 12f;
    private final Squad squad;
    private final UnitCard unitCard;
    private final UnitStatsWindow statsWindow;
    private final UiButton unitCardButton;
    private final UiButton statsButton;
    private final UiLabel menuHint;

    public GameBar(UiStyle ui, Localization translations, Squad squad, Runnable openMenu) {
        this.ui = ui;
        this.translations = translations;
        statsWindow = new UnitStatsWindow(ui, translations);
        unitCard = new UnitCard(ui, translations, Unit::rename);
        this.squad = squad;
        setFillParent(true);
        setTouchable(Touchable.childrenOnly);
        bottom().right().pad(MARGIN);

        var palette = ui.palette();
        var font = ui.fonts().primary();
        var drawables = ui.drawables();
        unitCardButton = inspectorButton(unitCard, statsWindow, unitCard::setMember);
        statsButton = inspectorButton(statsWindow, unitCard, statsWindow::setMember);
        var inspectorButtons = new Table();
        inspectorButtons.add(unitCardButton).height(34f).spaceRight(4f);
        inspectorButtons.add(statsButton).height(34f);
        add(inspectorButtons).expandX().left();

        var menuButton = new UiButton(ui, "");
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
        unitCardButton.setText(translations.get("unit.card"));
        statsButton.setText(translations.get("unit.stats"));
        menuHint.setText(translations.get("pause.title") + " (Esc)");
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        var selected = squad.selectedMembers();
        unitCardButton.setDisabled(selected.isEmpty());
        statsButton.setDisabled(selected.isEmpty());
        if (selected.isEmpty()) {
            closeInspector(unitCard);
            closeInspector(statsWindow);
        } else if (unitCard.getStage() != null) {
            unitCard.setMember(selected.getFirst());
        } else if (statsWindow.getStage() != null) {
            statsWindow.setMember(selected.getFirst());
        }
    }

    private UiButton inspectorButton(FloatingWindow window, FloatingWindow other, Consumer<Unit> showMember) {
        var button = new UiButton(ui, "");
        button.pad(0f, 12f, 0f, 12f);
        button.setDisabled(squad.selectedMembers().isEmpty());
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (window.getStage() != null) {
                    window.hide(null);
                    return;
                }
                var selected = squad.selectedMembers();
                if (!selected.isEmpty()) {
                    closeInspector(other);
                    showMember.accept(selected.getFirst());
                    window.open(getStage());
                }
            }
        });
        return button;
    }

    private static void closeInspector(FloatingWindow window) {
        if (window.getStage() != null) {
            window.hide(null);
        }
    }
}
