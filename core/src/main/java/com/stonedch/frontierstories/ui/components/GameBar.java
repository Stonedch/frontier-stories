package com.stonedch.frontierstories.ui.components;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Tooltip;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.data.Squad;
import com.stonedch.frontierstories.ecs.Entity;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.drawable.FramedDrawable;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;
import com.stonedch.frontierstories.ui.window.UnitCard;
import com.stonedch.frontierstories.ui.window.UnitStatsWindow;

import java.util.function.Consumer;

public final class GameBar extends Table {
    private static final float MARGIN = 12f;
    private final Squad squad;
    private final UnitCard unitCard = new UnitCard();
    private final UnitStatsWindow statsWindow = new UnitStatsWindow();
    private final UiButton unitCardButton;
    private final UiButton statsButton;
    private final UiLabel menuHint;

    public GameBar(Squad squad, Runnable openMenu) {
        this.squad = squad;
        setFillParent(true);
        setTouchable(Touchable.childrenOnly);
        bottom().right().pad(MARGIN);

        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        var drawables = UiDrawables.getInstance();
        unitCardButton = inspectorButton(unitCard, statsWindow, unitCard::setMember);
        statsButton = inspectorButton(statsWindow, unitCard, statsWindow::setMember);
        var inspectorButtons = new Table();
        inspectorButtons.add(unitCardButton).height(34f).spaceRight(4f);
        inspectorButtons.add(statsButton).height(34f);
        add(inspectorButtons).expandX().left();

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
        unitCardButton.setText(Localization.getInstance().get("unit.card"));
        statsButton.setText(Localization.getInstance().get("unit.stats"));
        menuHint.setText(Localization.getInstance().get("pause.title") + " (Esc)");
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

    private UiButton inspectorButton(FloatingWindow window, FloatingWindow other, Consumer<Entity> showMember) {
        var button = new UiButton("", UiFonts.getInstance().primary(), SettingsLoader.getInstance().palette,
            UiDrawables.getInstance());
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
