package com.stonedch.frontierstories.ui.window;

import com.badlogic.gdx.Gdx;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.ui.kit.window.ConfirmationWindow;

public final class QuitWindow extends ConfirmationWindow {
    public QuitWindow() {
        this(Localization.getInstance());
    }

    private QuitWindow(Localization localization) {
        super(localization.get("menu.quit"), localization.get("menu.quitPrompt"),
            localization.get("menu.quitConfirm"), Gdx.app::exit);
    }
}
