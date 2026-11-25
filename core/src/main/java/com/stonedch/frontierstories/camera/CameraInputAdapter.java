package com.stonedch.frontierstories.camera;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;

public final class CameraInputAdapter extends InputAdapter {
    private final CameraController camera;

    public CameraInputAdapter(CameraController camera) {
        this.camera = camera;
    }

    @Override
    public boolean scrolled(float amountX, float amountY) {
        if (amountY == 0f) {
            return false;
        }
        camera.scrollZoom(amountY);
        return true;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        if (button != Input.Buttons.MIDDLE) {
            return false;
        }
        camera.resetZoom();
        return true;
    }
}
