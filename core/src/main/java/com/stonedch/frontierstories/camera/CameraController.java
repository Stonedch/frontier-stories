package com.stonedch.frontierstories.camera;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Vector2;
import com.stonedch.frontierstories.config.camera.CameraSettings;
import com.stonedch.frontierstories.config.controls.ControlSettings;

import java.util.List;

public final class CameraController {
    private final Vector2 position = new Vector2();
    private final Vector2 direction = new Vector2();
    private final float panSpeed;
    private final float boostedPanSpeed;
    private final ControlSettings controls;

    public CameraController(CameraSettings camera, ControlSettings controls) {
        panSpeed = camera.panSpeed;
        boostedPanSpeed = panSpeed * camera.boostMultiplier;
        this.controls = controls;
    }

    public void update(Input input, float delta) {
        int horizontal = pressed(input, controls.cameraRight) - pressed(input, controls.cameraLeft);
        int vertical = pressed(input, controls.cameraDown) - pressed(input, controls.cameraUp);
        direction.set(horizontal, vertical).nor();
        float speed = pressed(input, controls.cameraBoost) == 1 ? boostedPanSpeed : panSpeed;
        position.mulAdd(direction, speed * delta);
    }

    public float x() {
        return position.x;
    }

    public float y() {
        return position.y;
    }

    private static int pressed(Input input, List<Integer> keys) {
        for (int key : keys) {
            if (input.isKeyPressed(key)) {
                return 1;
            }
        }
        return 0;
    }
}
