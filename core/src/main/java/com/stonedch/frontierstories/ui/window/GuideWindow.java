package com.stonedch.frontierstories.ui.window;

import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;

public final class GuideWindow extends FloatingWindow {
    public GuideWindow() {
        super(Localization.getInstance().get("menu.guide"));
        getCell(getContentTable()).minSize(320f, 160f);
    }

    @Override
    protected void updateLanguage() {
        getTitleLabel().setText(Localization.getInstance().get("menu.guide"));
    }
}
