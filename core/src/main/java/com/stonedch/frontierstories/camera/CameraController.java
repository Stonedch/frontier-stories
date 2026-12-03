package com.stonedch.frontierstories.camera;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Vector2;
import com.stonedch.frontierstories.config.camera.CameraSettings;
import com.stonedch.frontierstories.config.controls.ControlSettings.Action;
import com.stonedch.frontierstories.config.controls.ControlSettings;
import com.stonedch.frontierstories.features.movement.records.Position;
import com.stonedch.frontierstories.features.unit.Unit;

import java.util.List;

public final class CameraController {
    private final Vector2 position = new Vector2();
    private final Vector2 direction = new Vector2();
    private final Vector2 target = new Vector2();
    private final Vector2 offset = new Vector2();
    private final float panSpeed;
    private final float boostedPanSpeed;
    private final CameraSettings settings;
    private final ControlSettings controls;
    private float zoom;
    private float minimumViewZoom;

    public CameraController(CameraSettings camera, ControlSettings controls) {
        settings = camera;
        panSpeed = camera.panSpeed;
        boostedPanSpeed = panSpeed * camera.boostMultiplier;
        this.controls = controls;
        resetZoom();
    }

    public void update(Input input, float delta, float width, float height, List<Unit> members,
                       boolean keyboardEnabled) {
        float halfDiagonal = (float) Math.hypot(width, height) / 2f;
        minimumViewZoom = halfDiagonal / settings.viewRadius;
        if (members.isEmpty()) {
            return;
        }

        float centerRadius = centerRadius(width, height);
        constrain(position, centerRadius, members, false);
        if (!keyboardEnabled) {
            return;
        }

        var bindings = controls.current();
        int horizontal = pressed(input, bindings.get(Action.CAMERA_RIGHT)) - pressed(input, bindings.get(Action.CAMERA_LEFT));
        int vertical = pressed(input, bindings.get(Action.CAMERA_DOWN)) - pressed(input, bindings.get(Action.CAMERA_UP));
        if (horizontal == 0 && vertical == 0) {
            return;
        }
        direction.set(horizontal, vertical).nor();
        float speed = pressed(input, bindings.get(Action.CAMERA_BOOST)) == 1 ? boostedPanSpeed : panSpeed;
        target.set(position).mulAdd(direction, speed * delta / zoom());
        constrain(target, centerRadius, members, true);
    }

    private void constrain(Vector2 target, float radius, List<Unit> members, boolean panning) {
        float bestDistance = Float.POSITIVE_INFINITY;
        float x = position.x;
        float y = position.y;
        float panRadius = radius + 0.01f;
        for (var member : members) {
            var anchor = member.position();
            if (anchor == null || (panning && position.dst2(anchor.x(), anchor.y()) > panRadius * panRadius)) {
                continue;
            }
            offset.set(target.x - anchor.x(), target.y - anchor.y());
            if (offset.len2() <= radius * radius) {
                position.set(target);
                return;
            }
            offset.limit(radius).add(anchor.x(), anchor.y());
            float distance = offset.dst2(target);
            if (distance < bestDistance) {
                x = offset.x;
                y = offset.y;
                bestDistance = distance;
            }
        }
        position.set(x, y);
    }

    public void scrollZoom(float amountY) {
        zoom = (float) Math.clamp(zoom * Math.pow(settings.zoomFactor, -amountY),
            settings.minZoom, settings.maxZoom);
    }

    public void resetZoom() {
        zoom = settings.initialZoom;
    }

    public void centerOn(Position anchor) {
        position.set(anchor.x(), anchor.y());
    }

    public float zoom() {
        return Math.max(zoom, minimumViewZoom);
    }

    public float viewRadius() {
        return settings.viewRadius;
    }

    public float centerRadius(float viewportWidth, float viewportHeight) {
        float halfDiagonal = (float) Math.hypot(viewportWidth, viewportHeight) / 2f;
        return Math.max(0f, viewRadius() - halfDiagonal / zoom());
    }

    public float x() {
        return position.x;
    }

    public float y() {
        return position.y;
    }

    private static int pressed(Input input, List<Integer> keys) {
        for (int key : keys) {
            if (key != ControlSettings.UNBOUND && input.isKeyPressed(key)) {
                return 1;
            }
        }
        return 0;
    }
}
