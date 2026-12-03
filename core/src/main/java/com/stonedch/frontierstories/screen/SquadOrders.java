package com.stonedch.frontierstories.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.stonedch.frontierstories.camera.CameraController;
import com.stonedch.frontierstories.features.movement.records.Position;
import com.stonedch.frontierstories.features.squad.Squad;
import com.stonedch.frontierstories.features.unit.Unit;
import com.stonedch.frontierstories.gameplay.Formation;
import com.stonedch.frontierstories.render.unit.SpriteRenderSystem;

import java.util.List;
import java.util.Map;

final class SquadOrders implements Disposable {
    private static final float DRAG_THRESHOLD = 6f;
    private static final float SPACING = SpriteRenderSystem.UNIT_SIZE;
    private final Squad squad;
    private final Viewport viewport;
    private final CameraController camera;
    private final ShapeRenderer lines = new ShapeRenderer();
    private final Color color;
    private final Vector2 originScreen = new Vector2();
    private final Vector2 pointerScreen = new Vector2();
    private final Vector2 originWorld = new Vector2();
    private final Vector2 pointerWorld = new Vector2();
    private List<Unit> ordered = List.of();
    private boolean dragging;

    SquadOrders(Squad squad, Viewport viewport, CameraController camera, int color) {
        this.color = new Color(color);
        this.squad = squad;
        this.viewport = viewport;
        this.camera = camera;
    }

    boolean isActive() {
        return !ordered.isEmpty();
    }

    boolean begin(int screenX, int screenY) {
        ordered = squad.selectedMembers();
        if (ordered.isEmpty()) {
            return false;
        }
        originScreen.set(screenX, screenY);
        pointerScreen.set(originScreen);
        toWorld(originWorld.set(originScreen));
        dragging = false;
        return true;
    }

    boolean drag(int screenX, int screenY) {
        if (ordered.isEmpty()) {
            return false;
        }
        pointerScreen.set(screenX, screenY);
        dragging |= originScreen.dst2(pointerScreen) >= DRAG_THRESHOLD * DRAG_THRESHOLD;
        return true;
    }

    boolean finish(int screenX, int screenY) {
        if (!drag(screenX, screenY)) {
            return false;
        }
        destinations().forEach(Unit::orderMove);
        return cancel();
    }

    boolean cancel() {
        boolean active = !ordered.isEmpty();
        ordered = List.of();
        dragging = false;
        return active;
    }

    void toWorld(Vector2 point) {
        viewport.unproject(point);
        point.set(camera.x() + (point.x - viewport.getWorldWidth() / 2f) / camera.zoom(),
            camera.y() + (point.y - viewport.getWorldHeight() / 2f) / camera.zoom());
    }

    private Map<Unit, Position> destinations() {
        toWorld(pointerWorld.set(pointerScreen));
        return Formation.destinations(squad, ordered, new Position(originWorld.x, originWorld.y),
            new Position(pointerWorld.x, pointerWorld.y), dragging, SPACING);
    }

    void draw(Matrix4 projection) {
        var preview = dragging ? destinations() : Map.<Unit, Position>of();
        float pixel = viewport.getWorldWidth() / viewport.getScreenWidth() / camera.zoom();
        lines.setProjectionMatrix(projection);
        lines.begin(ShapeRenderer.ShapeType.Filled);
        lines.setColor(color);
        for (var member : squad.selectedMembers()) {
            drawRoute(member.position(), preview.getOrDefault(member, member.target()), pixel);
        }
        Position first = null;
        Position last = null;
        for (var target : preview.values()) {
            if (first == null) {
                first = target;
            }
            last = target;
        }
        drawRoute(first, last, pixel);
        for (var target : preview.values()) {
            lines.circle(target.x(), -target.y(), 3f * pixel, 12);
        }
        lines.end();
    }

    private void drawRoute(Position from, Position to, float width) {
        if (from != null && to != null && !from.equals(to)) {
            lines.rectLine(from.x(), -from.y(), to.x(), -to.y(), width);
        }
    }

    @Override
    public void dispose() {
        lines.dispose();
    }
}
