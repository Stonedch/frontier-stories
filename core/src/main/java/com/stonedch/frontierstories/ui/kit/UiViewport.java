package com.stonedch.frontierstories.ui.kit;

import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.config.ui.InterfaceSettings;

public final class UiViewport extends ExtendViewport {
    private final InterfaceSettings settings = SettingsLoader.getInstance().userInterface;
    private final float baseWidth;
    private final float baseHeight;
    private int scalePercent;
    private int windowWidth;
    private int windowHeight;

    public UiViewport(float width, float height) {
        super(width, height);
        baseWidth = width;
        baseHeight = height;
    }

    @Override
    public void update(int width, int height, boolean centerCamera) {
        windowWidth = width;
        windowHeight = height;
        scalePercent = settings.scalePercent();
        float scale = scalePercent / 100f;
        setMinWorldWidth(baseWidth / scale);
        setMinWorldHeight(baseHeight / scale);
        super.update(width, height, centerCamera);
    }

    public boolean refreshScale() {
        if (scalePercent == settings.scalePercent() || windowWidth <= 0 || windowHeight <= 0) {
            return false;
        }
        update(windowWidth, windowHeight, true);
        return true;
    }
}
