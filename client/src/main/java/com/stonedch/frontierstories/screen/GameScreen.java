package com.stonedch.frontierstories.screen;

import com.badlogic.gdx.utils.ScreenUtils;
import com.stonedch.frontierstories.bootstrap.Bootstrap;

import java.util.List;

public class GameScreen extends Screen {
    private Bootstrap bootstrap;

    @Override
    public void show() {
        if (bootstrap == null) {
            bootstrap = new Bootstrap(List.of());
        }
    }

    @Override
    public void render(float delta) {
        bootstrap.update(delta);
        ScreenUtils.clear(0f, 0f, 0f, 1f);
    }

    @Override
    public void dispose() {
        if (bootstrap != null) {
            var current = bootstrap;
            bootstrap = null;
            current.close();
        }
    }
}
