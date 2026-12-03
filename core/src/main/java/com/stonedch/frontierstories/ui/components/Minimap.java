package com.stonedch.frontierstories.ui.components;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.stonedch.frontierstories.camera.CameraController;
import com.stonedch.frontierstories.features.movement.records.Position;
import com.stonedch.frontierstories.features.squad.Squad;
import com.stonedch.frontierstories.features.unit.Unit;
import com.stonedch.frontierstories.ui.kit.UiStyle;
import com.stonedch.frontierstories.ui.kit.drawable.FramedDrawable;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;

import java.util.List;
import java.util.Objects;

public final class Minimap extends Actor {
    private final UiStyle ui;
    private static final float INSET = 2f;
    private static final int LIMIT_SEGMENTS = 72;
    private static final float LIMIT_STEP = MathUtils.PI2 / LIMIT_SEGMENTS;

    private final Squad squad;
    private final CameraController camera;
    private final Viewport viewport;
    private final UiDrawables drawables;
    private final FramedDrawable background;
    private final FramedDrawable cameraFrame;
    private final Color memberColor;
    private final Color selectedColor;
    private MapView dragView;

    public Minimap(UiStyle ui, Squad squad, CameraController camera, Viewport viewport) {
        this.ui = ui;
        this.drawables = ui.drawables();
        this.squad = squad;
        this.camera = camera;
        this.viewport = viewport;
        var palette = ui.palette();
        background = new FramedDrawable(drawables, palette.surface, palette.border);
        cameraFrame = new FramedDrawable(drawables, 0, palette.mutedText);
        memberColor = new Color(palette.accent);
        selectedColor = new Color(palette.text);
        addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                if (pointer != 0 || button != Input.Buttons.LEFT) {
                    return false;
                }
                var view = currentView();
                if (!(view.scale() > 0f) || !Float.isFinite(view.scale())) {
                    return false;
                }
                dragView = view;
                moveCamera(x, y);
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                if (dragView != null) {
                    moveCamera(x, y);
                }
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                if (dragView != null && !event.isTouchFocusCancel()) {
                    moveCamera(x, y);
                }
                dragView = null;
            }
        });
    }

    private MapView currentView() {
        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        for (var anchor : cameraAnchors()) {
            var position = anchor.position();
            if (position != null) {
                minX = Math.min(minX, position.x());
                minY = Math.min(minY, position.y());
                maxX = Math.max(maxX, position.x());
                maxY = Math.max(maxY, position.y());
            }
        }
        if (minX == Float.POSITIVE_INFINITY) {
            minX = maxX = camera.x();
            minY = maxY = camera.y();
        }
        float diameter = camera.viewRadius() * 2f;
        float scale = Math.min((getWidth() - INSET * 2f) / (maxX - minX + diameter),
            (getHeight() - INSET * 2f) / (maxY - minY + diameter));
        return new MapView(minX + (maxX - minX) / 2f, minY + (maxY - minY) / 2f, scale);
    }

    private List<Unit> cameraAnchors() {
        var selected = squad.selectedMembers();
        return selected.isEmpty() ? squad.members() : selected;
    }

    private void moveCamera(float x, float y) {
        float localX = Math.clamp(x, 0f, getWidth()) - getWidth() / 2f;
        float localY = Math.clamp(y, 0f, getHeight()) - getHeight() / 2f;
        camera.centerOn(new Position(dragView.x() + localX / dragView.scale(),
            dragView.y() - localY / dragView.scale()));
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float width = getWidth();
        float height = getHeight();
        float viewWidth = viewport.getWorldWidth() / camera.zoom();
        float viewHeight = viewport.getWorldHeight() / camera.zoom();
        if (width <= INSET * 2f || height <= INSET * 2f || viewWidth <= 0f || viewHeight <= 0f) {
            return;
        }

        // Keep the map anchored during a drag so the cursor continues to point at the same world position.
        var view = dragView == null ? currentView() : dragView;
        float scale = view.scale();
        float centerX = getX() + width / 2f;
        float centerY = getY() + height / 2f;
        float frameWidth = viewWidth * scale;
        float frameHeight = viewHeight * scale;

        float previousColor = batch.getPackedColor();
        batch.setColor(1f, 1f, 1f, parentAlpha);
        background.draw(batch, getX(), getY(), width, height);
        drawCameraLimit(batch, view, centerX, centerY, parentAlpha);
        float frameX = centerX + (camera.x() - view.x()) * scale - frameWidth / 2f;
        float frameY = centerY - (camera.y() - view.y()) * scale - frameHeight / 2f;
        float leftEdge = Math.max(frameX, getX() + INSET);
        float bottomEdge = Math.max(frameY, getY() + INSET);
        float rightEdge = Math.min(frameX + frameWidth, getX() + width - INSET);
        float topEdge = Math.min(frameY + frameHeight, getY() + height - INSET);
        cameraFrame.draw(batch, leftEdge, bottomEdge, rightEdge - leftEdge, topEdge - bottomEdge);
        var selected = squad.selectedMembers();
        for (var member : squad.members()) {
            var position = member.position();
            if (position == null) {
                continue;
            }
            boolean active = selected.contains(member);
            float size = active ? 5f : 3f;
            float left = centerX + (position.x() - view.x()) * scale - size / 2f;
            float bottom = centerY - (position.y() - view.y()) * scale - size / 2f;
            if (left >= getX() + INSET && bottom >= getY() + INSET
                && left + size <= getX() + width - INSET && bottom + size <= getY() + height - INSET) {
                drawables.rectangle(batch, left, bottom, size, size, active ? selectedColor : memberColor, parentAlpha);
            }
        }
        batch.setPackedColor(previousColor);
    }

    private void drawCameraLimit(Batch batch, MapView view, float centerX, float centerY, float alpha) {
        float radius = camera.centerRadius(viewport.getWorldWidth(), viewport.getWorldHeight());
        if (radius <= 0f) {
            return;
        }
        var anchors = cameraAnchors().stream().map(entity -> entity.position())
            .filter(Objects::nonNull).distinct().toList();
        if (anchors.isEmpty()) {
            return;
        }
        batch.flush();
        if (!clipBegin(getX() + INSET, getY() + INSET, getWidth() - INSET * 2f, getHeight() - INSET * 2f)) {
            return;
        }
        for (var anchor : anchors) {
            float x = centerX + (anchor.x() - view.x()) * view.scale();
            float y = centerY - (anchor.y() - view.y()) * view.scale();
            float mapRadius = radius * view.scale();
            for (int i = 0; i < LIMIT_SEGMENTS; i++) {
                float start = i * LIMIT_STEP;
                float middle = start + LIMIT_STEP / 2f;
                float worldX = anchor.x() + MathUtils.cos(middle) * radius;
                float worldY = anchor.y() - MathUtils.sin(middle) * radius;
                // Only draw arcs on the outer edge of the combined camera area.
                if (anchors.stream().anyMatch(other -> other != anchor
                    && Vector2.dst2(worldX, worldY, other.x(), other.y()) < radius * radius)) {
                    continue;
                }
                float end = start + LIMIT_STEP;
                drawables.line(batch, x + MathUtils.cos(start) * mapRadius, y + MathUtils.sin(start) * mapRadius,
                    x + MathUtils.cos(end) * mapRadius, y + MathUtils.sin(end) * mapRadius, 1f, memberColor, alpha * 0.05f);
            }
        }
        batch.flush();
        clipEnd();
    }

    private record MapView(float x, float y, float scale) {
    }
}
