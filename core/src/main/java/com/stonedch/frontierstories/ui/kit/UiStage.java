package com.stonedch.frontierstories.ui.kit;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.stonedch.frontierstories.config.ui.InterfaceSettings;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;

import java.util.ArrayList;
import java.util.List;

public final class UiStage extends Stage {
    private final List<Runnable> languageBindings = new ArrayList<>();
    private final UiViewport viewport;
    private final Localization translations;
    private String language;
    private boolean layoutDirty = true;

    public UiStage(float width, float height, InterfaceSettings settings, Localization translations) {
        this(new UiViewport(width, height, settings), translations);
    }

    private UiStage(UiViewport viewport, Localization translations) {
        super(viewport);
        this.viewport = viewport;
        this.translations = translations;
        language = translations.language();
    }

    public void bindLanguage(Runnable updateText) {
        languageBindings.add(updateText);
        updateText.run();
        layoutDirty = true;
    }

    public void resize(int width, int height) {
        if (width > 0 && height > 0) {
            viewport.update(width, height, true);
            layoutDirty = true;
        }
    }

    @Override
    public void act(float delta) {
        if (viewport.refreshScale()) {
            layoutDirty = true;
        }
        refreshLanguage();
        if (layoutDirty) {
            layoutDirty = false;
            refreshLayout();
        }
        super.act(delta);
    }

    @Override
    public void draw() {
        viewport.apply();
        super.draw();
    }

    @Override
    public void dispose() {
        languageBindings.clear();
        super.dispose();
    }

    private void refreshLanguage() {
        String selected = translations.language();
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
