package com.stonedch.frontierstories.ui.window;

import com.badlogic.gdx.Gdx;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.ui.kit.UiStyle;
import com.stonedch.frontierstories.ui.kit.window.ConfirmationWindow;

public final class QuitWindow extends ConfirmationWindow {
    public QuitWindow(UiStyle ui, Localization localization) {
        super(ui, localization, localization.get("menu.quit"), localization.get("menu.quitPrompt"),
            localization.get("menu.quitConfirm"), Gdx.app::exit);
    }
}
