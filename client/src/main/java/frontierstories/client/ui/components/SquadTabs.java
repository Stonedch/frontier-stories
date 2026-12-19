package frontierstories.client.ui.components;

import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import frontierstories.client.input.SquadSelection;
import frontierstories.client.localization.Localization;
import frontierstories.client.ui.kit.UiTheme;
import frontierstories.client.ui.kit.button.UiButton;

import java.util.ArrayList;
import java.util.List;

public final class SquadTabs extends WidgetGroup {
    private static final float WIDTH = 140;

    private static final float HEIGHT = 30;

    private static final float GAP = 4;

    private final UiTheme theme;

    private final SquadSelection selection;

    private final List<UiButton> tabs = new ArrayList<>();

    private int revision = -1;

    private int columns = 1;

    public SquadTabs(UiTheme theme, SquadSelection selection) {
        this.theme = theme;
        this.selection = selection;
        setTouchable(Touchable.childrenOnly);
        setTransform(false);
        refresh();
    }

    private void refresh() {
        var roster = selection.roster();
        if (revision != roster.revision()) {
            revision = roster.revision();
            clearChildren();
            tabs.clear();
            for (var squad : roster.squads()) {
                var tab = new UiButton((tabs.size() + 1) + ". " + Localization.displayName(squad.name()), theme.accent,
                    () -> selection.activate(squad));
                tab.getLabel().setEllipsis(true);
                tab.getLabelCell().minWidth(0);
                tab.setProgrammaticChangeEvents(false);
                tabs.add(tab);
                addActor(tab);
            }
            invalidateHierarchy();
        }
        int active = roster.squads().indexOf(selection.active());
        for (int i = 0; i < tabs.size(); i++) tabs.get(i).setChecked(i == active);
    }

    @Override
    public void act(float delta) {
        refresh();
        super.act(delta);
    }

    @Override
    public float getPrefHeight() {
        int rows = (tabs.size() + columns - 1) / columns;
        return rows * (HEIGHT + GAP) - GAP;
    }

    @Override
    public void layout() {
        int count = Math.max(1, (int) ((getWidth() + GAP) / (WIDTH + GAP)));
        if (columns != count) {
            columns = count;
            invalidateHierarchy();
        }
        for (int i = 0; i < tabs.size(); i++) {
            tabs.get(i).setBounds((i % columns) * (WIDTH + GAP),
                getHeight() - HEIGHT - (i / columns) * (HEIGHT + GAP), Math.min(WIDTH, getWidth()), HEIGHT);
        }
    }
}
