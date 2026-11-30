package com.stonedch.frontierstories.ui.components;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.stonedch.frontierstories.camera.CameraController;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.data.Squad;
import com.stonedch.frontierstories.ecs.component.Position;
import com.stonedch.frontierstories.ui.kit.drawable.FramedDrawable;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;

public final class Minimap extends Actor {
    private static final float VIEW_MULTIPLIER = 5f;
    private static final float INSET = 2f;

    private final Squad squad;
    private final CameraController camera;
    private final Viewport viewport;
    private final UiDrawables drawables = UiDrawables.getInstance();
    private final FramedDrawable background;
    private final FramedDrawable cameraFrame;
    private final Color memberColor;
    private final Color selectedColor;

    public Minimap(Squad squad, CameraController camera, Viewport viewport) {
        this.squad = squad;
        this.camera = camera;
        this.viewport = viewport;
        var palette = SettingsLoader.getInstance().palette;
        background = new FramedDrawable(drawables, palette.background, palette.border);
        cameraFrame = new FramedDrawable(drawables, 0, palette.mutedText);
        memberColor = new Color(palette.accent);
        selectedColor = new Color(palette.text);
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

        float scale = Math.min((width - INSET * 2f) / viewWidth, (height - INSET * 2f) / viewHeight)
            / VIEW_MULTIPLIER;
        float centerX = getX() + width / 2f;
        float centerY = getY() + height / 2f;
        float frameWidth = viewWidth * scale;
        float frameHeight = viewHeight * scale;

        float previousColor = batch.getPackedColor();
        batch.setColor(1f, 1f, 1f, parentAlpha);
        background.draw(batch, getX(), getY(), width, height);
        cameraFrame.draw(batch, centerX - frameWidth / 2f, centerY - frameHeight / 2f, frameWidth, frameHeight);
        var selected = squad.selectedMembers();
        for (var member : squad.members()) {
            var position = member.get(Position.class);
            if (position == null) {
                continue;
            }
            boolean active = selected.contains(member);
            float size = active ? 5f : 3f;
            float left = centerX + (position.x() - camera.x()) * scale - size / 2f;
            float bottom = centerY - (position.y() - camera.y()) * scale - size / 2f;
            if (left >= getX() + INSET && bottom >= getY() + INSET
                && left + size <= getX() + width - INSET && bottom + size <= getY() + height - INSET) {
                drawables.rectangle(batch, left, bottom, size, size, active ? selectedColor : memberColor, parentAlpha);
            }
        }
        batch.setPackedColor(previousColor);
    }
}
