package com.stonedch.frontierstories;

import com.badlogic.gdx.Game;
import com.stonedch.frontierstories.screen.GameScreen;

public final class FrontierStories extends Game {
    @Override
    public void create() {
        setScreen(new GameScreen());
    }

    @Override
    public void dispose() {
        var current = getScreen();
        if (current != null) {
            setScreen(null);
            current.dispose();
        }
    }
}
