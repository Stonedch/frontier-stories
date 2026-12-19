package frontierstories.common.components;

import frontierstories.common.config.MovementSettings;
import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.WorldBounds;

import java.util.ArrayList;
import java.util.List;

import java.util.stream.Collectors;
import java.util.function.Consumer;

public record MovementComponent(float groundSpeed, float spaceSpeed, float velocityX, float velocityY,
                                List<Target> route, double brakingSecondsLeft) implements Component {
    static Consumer<Entity> define(ComponentForm form, MovementComponent initial) {
        var start = initial == null
            ? new MovementComponent(MovementSettings.GROUND.baseSpeed(), MovementSettings.SPACE.baseSpeed()) : initial;
        var ground = form.number("groundSpeed", start.groundSpeed());
        var space = form.number("spaceSpeed", start.spaceSpeed());
        var vx = form.number("velocityX", start.velocityX());
        var vy = form.number("velocityY", start.velocityY());
        var points = start.route().stream().map(p -> p.x() + "," + p.y()).collect(Collectors.joining("; "));
        var route = form.text("route (x,y; x,y)", points);
        return entity -> {
            var current = initial == null ? start : entity.get(MovementComponent.class);
            var path = points.equals(route.value()) ? current.route() : parseRoute(route.value());
            float x = vx.orCurrent(current.velocityX());
            float y = vy.orCurrent(current.velocityY());
            entity.add(new MovementComponent(ground.orCurrent(current.groundSpeed()), space.orCurrent(current.spaceSpeed()),
                x, y, path, current.brakingSecondsLeft()));
        };
    }

    private static List<Target> parseRoute(String value) {
        var result = new ArrayList<Target>();
        if (value.isBlank()) return result;
        for (var point : value.split(";", -1)) {
            var pair = point.split(",", -1);
            if (pair.length != 2) throw new IllegalArgumentException("editor.invalidRoute");
            result.add(new Target(ComponentForm.parseNumber(pair[0]), ComponentForm.parseNumber(pair[1])));
        }
        return result;
    }

    public MovementComponent {
        if (!(groundSpeed >= 1 && groundSpeed <= 512 && spaceSpeed >= 1 && spaceSpeed <= 512)) {
            throw new IllegalArgumentException("editor.invalidSpeed");
        }
        if (!Float.isFinite(velocityX) || !Float.isFinite(velocityY)) {
            throw new IllegalArgumentException("editor.invalidNumber");
        }
        for (int i = 0; i < route.size(); i++) {
            var point = route.get(i);
            if (!WorldBounds.contains(point.x(), point.y())) {
                route = route.subList(0, i);
                break;
            }
        }
        route = List.copyOf(route);
        if (velocityX == 0 && velocityY == 0) brakingSecondsLeft = 0;
        if (brakingSecondsLeft < 0 || !Double.isFinite(brakingSecondsLeft)) {
            throw new IllegalArgumentException("Invalid braking duration");
        }
    }

    public MovementComponent(float groundSpeed, float spaceSpeed, float velocityX, float velocityY, List<Target> route) {
        this(groundSpeed, spaceSpeed, velocityX, velocityY, route, 0);
    }

    public MovementComponent(float groundSpeed, float spaceSpeed) {
        this(groundSpeed, spaceSpeed, 0, 0, List.of());
    }

    public MovementComponent withDestination(Target target, boolean append) {
        return withPath(List.of(target), append);
    }

    public MovementComponent withPath(List<Target> path, boolean append) {
        if (!append || route.isEmpty()) {
            return new MovementComponent(groundSpeed, spaceSpeed, velocityX, velocityY, path,
                MovementSettings.SPACE_BRAKING_SECONDS);
        }
        var points = new ArrayList<>(route);
        points.addAll(path);
        return new MovementComponent(groundSpeed, spaceSpeed, velocityX, velocityY, points, brakingSecondsLeft);
    }

    public record Target(float x, float y) {
        public Target {
            if (!Float.isFinite(x) || !Float.isFinite(y)) throw new IllegalArgumentException("Invalid destination");
        }
    }
}
