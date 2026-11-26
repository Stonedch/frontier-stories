package com.stonedch.frontierstories.ui.kit;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;

import java.util.ArrayList;
import java.util.List;

public final class UiStage extends Stage {
    private final List<Runnable> languageBindings = new ArrayList<>();
    private String language = Localization.getInstance().language();
    private boolean layoutDirty = true;

    public UiStage(Viewport viewport) {
        super(viewport);
    }

    public void bindLanguage(Runnable updateText) {
        languageBindings.add(updateText);
        updateText.run();
        layoutDirty = true;
    }

    public void resize(int width, int height) {
        if (width > 0 && height > 0) {
            getViewport().update(width, height, true);
            layoutDirty = true;
        }
    }

    @Override
    public void act(float delta) {
        refreshLanguage();
        if (layoutDirty) {
            layoutDirty = false;
            refreshLayout();
        }
        super.act(delta);
    }

    private void refreshLanguage() {
        String selected = Localization.getInstance().language();
        if (selected.equals(language)) {
            return;
        }
        language = selected;
        for (var updateText : languageBindings) {
            updateText.run();
        }
        for (Actor actor : getActors()) {
            if (actor instanceof FloatingWindow window) {
                window.refreshLanguage();
            }
        }
        layoutDirty = true;
    }

    private void refreshLayout() {
        invalidateTree(getRoot());
        for (Actor actor : getActors()) {
            if (actor instanceof FloatingWindow window) {
                window.fitToStage();
            }
            if (actor instanceof Layout layout) {
                layout.validate();
            }
        }
    }

    private static void invalidateTree(Actor actor) {
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                invalidateTree(child);
            }
        }
        if (actor instanceof Layout layout) {
            layout.invalidate();
        }
    }
}
