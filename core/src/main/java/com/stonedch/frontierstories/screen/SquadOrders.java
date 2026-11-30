package com.stonedch.frontierstories.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.stonedch.frontierstories.camera.CameraController;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.data.Squad;
import com.stonedch.frontierstories.ecs.Entity;
import com.stonedch.frontierstories.ecs.component.Position;
import com.stonedch.frontierstories.ecs.component.Movement;
import com.stonedch.frontierstories.ecs.system.SpriteRenderSystem;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class SquadOrders implements Disposable {
    private static final float DRAG_THRESHOLD = 6f;
    private static final float SPACING = SpriteRenderSystem.UNIT_SIZE;
    private final Squad squad;
    private final Viewport viewport;
    private final CameraController camera;
    private final ShapeRenderer lines = new ShapeRenderer();
    private final Color color = new Color(SettingsLoader.getInstance().palette.mutedText);
    private final Vector2 originScreen = new Vector2();
    private final Vector2 pointerScreen = new Vector2();
    private final Vector2 originWorld = new Vector2();
    private final Vector2 pointerWorld = new Vector2();
    private List<Entity> ordered = List.of();
    private boolean dragging;

    SquadOrders(Squad squad, Viewport viewport, CameraController camera) {
        this.squad = squad;
        this.viewport = viewport;
        this.camera = camera;
    }

    boolean isActive() {
        return !ordered.isEmpty();
    }

    boolean begin(int screenX, int screenY) {
        ordered = squad.selectedMembers().stream()
            .filter(member -> member.get(Position.class) != null && member.get(Movement.class) != null)
            .toList();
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
        destinations().forEach((member, target) -> member.get(Movement.class).setTarget(target));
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

    private Map<Entity, Position> destinations() {
        toWorld(pointerWorld.set(pointerScreen));
        var members = ordered.stream()
            .filter(member -> squad.members().contains(member) && member.get(Position.class) != null
                && member.get(Movement.class) != null)
            .toList();
        var targets = new LinkedHashMap<Entity, Position>();
        if (members.isEmpty()) {
            return targets;
        }
        if (dragging && members.size() > 1) {
            float length = originWorld.dst(pointerWorld);
            var axis = new Vector2(pointerWorld).sub(originWorld);
            if (axis.isZero()) {
                axis.set(1f, 0f);
            }
            axis.nor();
            float spacing = Math.max(SPACING, length / (members.size() - 1));
            var sorted = members.stream().sorted(Comparator.comparingDouble(member -> {
                var position = member.get(Position.class);
                return axis.dot(position.x(), position.y());
            })).toList();
            for (int i = 0; i < sorted.size(); i++) {
                targets.put(sorted.get(i),
                    new Position(originWorld.x + axis.x * spacing * i, originWorld.y + axis.y * spacing * i));
            }
        } else {
            targets.put(members.getFirst(), new Position(pointerWorld.x, pointerWorld.y));
            int surrounding = members.size() - 1;
            float radius = surrounding <= 2 ? SPACING
                : Math.max(SPACING, (float) (SPACING / (2 * Math.sin(Math.PI / surrounding))));
            for (int i = 0; i < surrounding; i++) {
                double angle = 2 * Math.PI * i / surrounding;
                targets.put(members.get(i + 1), new Position(pointerWorld.x + radius * (float) Math.cos(angle),
                    pointerWorld.y + radius * (float) Math.sin(angle)));
            }
        }
        return targets;
    }

    void draw(Matrix4 projection) {
        var preview = dragging ? destinations() : Map.<Entity, Position>of();
        float pixel = viewport.getWorldWidth() / viewport.getScreenWidth() / camera.zoom();
        lines.setProjectionMatrix(projection);
        lines.begin(ShapeRenderer.ShapeType.Filled);
        lines.setColor(color);
        for (var member : squad.selectedMembers()) {
            var movement = member.get(Movement.class);
            if (movement != null) {
                drawRoute(member.get(Position.class), preview.getOrDefault(member, movement.target()), pixel);
            }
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
