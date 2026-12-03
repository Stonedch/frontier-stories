package com.stonedch.frontierstories.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.stonedch.frontierstories.features.squad.Squad;
import com.stonedch.frontierstories.gameplay.SquadPicking;
import com.stonedch.frontierstories.render.unit.SpriteRenderSystem;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;

import java.util.function.Consumer;

final class SquadSelection extends Actor {
    private static final float DRAG_THRESHOLD = 6f;
    private static final float UNIT_HALF_SIZE = SpriteRenderSystem.UNIT_SIZE / 2f;

    private final Squad squad;
    private final Vector2 origin = new Vector2();
    private final Vector2 pointer = new Vector2();
    private final Vector2 first = new Vector2();
    private final Vector2 last = new Vector2();
    private final Color color;
    private final UiDrawables drawables;
    private boolean active;
    private boolean dragging;
    private boolean extend;

    SquadSelection(Squad squad, int color, UiDrawables drawables) {
        this.color = new Color(color);
        this.drawables = drawables;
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
            SquadPicking.selectBox(squad, first.x, first.y, last.x, last.y, UNIT_HALF_SIZE, extend);
        } else {
            SquadPicking.selectAt(squad, last.x, last.y, UNIT_HALF_SIZE, extend);
        }
        return cancel();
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
        drawables.rectangle(batch, Math.min(first.x, last.x), Math.min(first.y, last.y),
            Math.abs(last.x - first.x), Math.abs(last.y - first.y), color, parentAlpha * 0.2f);
    }
}
