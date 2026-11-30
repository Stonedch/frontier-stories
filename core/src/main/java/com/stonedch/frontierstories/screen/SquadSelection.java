package com.stonedch.frontierstories.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.data.Squad;
import com.stonedch.frontierstories.ecs.Entity;
import com.stonedch.frontierstories.ecs.component.Position;
import com.stonedch.frontierstories.ecs.system.SpriteRenderSystem;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;

import java.util.ArrayList;
import java.util.function.Consumer;

final class SquadSelection extends Actor {
    private static final float DRAG_THRESHOLD = 6f;
    private static final float UNIT_HALF_SIZE = SpriteRenderSystem.UNIT_SIZE / 2f;

    private final Squad squad;
    private final Vector2 origin = new Vector2();
    private final Vector2 pointer = new Vector2();
    private final Vector2 first = new Vector2();
    private final Vector2 last = new Vector2();
    private final Color color = new Color(SettingsLoader.getInstance().palette.mutedText);
    private boolean active;
    private boolean dragging;
    private boolean extend;

    SquadSelection(Squad squad) {
        this.squad = squad;
        setTouchable(Touchable.disabled);
    }

    boolean isActive() {
        return active;
    }

    void begin(int x, int y, boolean extend) {
        origin.set(x, y);
        pointer.set(origin);
        this.extend = extend;
        active = true;
        dragging = false;
    }

    boolean drag(int x, int y) {
        if (!active) {
            return false;
        }
        pointer.set(x, y);
        dragging |= origin.dst2(pointer) >= DRAG_THRESHOLD * DRAG_THRESHOLD;
        return true;
    }

    boolean finish(int x, int y, Consumer<Vector2> toWorld) {
        if (!drag(x, y)) {
            return false;
        }
        toWorld.accept(last.set(pointer));
        if (dragging) {
            toWorld.accept(first.set(origin));
            selectBox();
        } else {
            selectAtPointer();
        }
        return cancel();
    }

    private void selectAtPointer() {
        for (var member : squad.members().reversed()) {
            var position = member.get(Position.class);
            if (position != null && Math.abs(last.x - position.x()) <= UNIT_HALF_SIZE
                && Math.abs(last.y - position.y()) <= UNIT_HALF_SIZE) {
                if (extend) {
                    squad.toggle(member);
                } else {
                    squad.select(member);
                }
                return;
            }
        }
    }

    private void selectBox() {
        float left = Math.min(first.x, last.x);
        float right = Math.max(first.x, last.x);
        float top = Math.min(first.y, last.y);
        float bottom = Math.max(first.y, last.y);
        var enclosed = new ArrayList<Entity>();
        for (var member : squad.members()) {
            var position = member.get(Position.class);
            if (position != null && position.x() + UNIT_HALF_SIZE >= left && position.x() - UNIT_HALF_SIZE <= right
                && position.y() + UNIT_HALF_SIZE >= top && position.y() - UNIT_HALF_SIZE <= bottom) {
                enclosed.add(member);
            }
        }
        squad.selectMembers(enclosed, extend);
    }

    boolean cancel() {
        boolean wasActive = active;
        active = false;
        dragging = false;
        return wasActive;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        if (!dragging) {
            return;
        }
        getStage().screenToStageCoordinates(first.set(origin));
        getStage().screenToStageCoordinates(last.set(pointer));
        UiDrawables.getInstance().rectangle(batch, Math.min(first.x, last.x), Math.min(first.y, last.y),
            Math.abs(last.x - first.x), Math.abs(last.y - first.y), color, parentAlpha * 0.2f);
    }
}
