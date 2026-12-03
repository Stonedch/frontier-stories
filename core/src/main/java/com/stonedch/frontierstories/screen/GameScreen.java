package com.stonedch.frontierstories.screen;

import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.utils.ScreenUtils;
import com.stonedch.frontierstories.ecs.World;
import com.stonedch.frontierstories.module.ModuleLoader;

public final class GameScreen extends ScreenAdapter {
    private final World world;

    public GameScreen() {
        world = new World();
        new ModuleLoader().load(world);
    }

    @Override
    public void render(float delta) {
        world.update(delta);
    }

    @Override
    public void dispose() {
        world.clear();
    }
}
