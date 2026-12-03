package com.stonedch.frontierstories.gameplay;

import com.badlogic.gdx.math.Vector2;
import com.stonedch.frontierstories.features.movement.records.Position;
import com.stonedch.frontierstories.features.squad.Squad;
import com.stonedch.frontierstories.features.unit.Unit;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Formation {
    private Formation() {
    }

    public static Map<Unit, Position> destinations(Squad squad, List<Unit> ordered, Position origin, Position pointer,
                                                  boolean dragging, float minimumSpacing) {
        var eligible = ordered.stream()
            .filter(member -> squad.members().contains(member))
            .toList();
        var targets = new LinkedHashMap<Unit, Position>();
        if (eligible.isEmpty()) {
            return Collections.unmodifiableMap(targets);
        }
        if (dragging && eligible.size() > 1) {
            float length = Vector2.dst(origin.x(), origin.y(), pointer.x(), pointer.y());
            var axis = new Vector2(pointer.x() - origin.x(), pointer.y() - origin.y());
            if (axis.isZero()) {
                axis.set(1f, 0f);
            }
            axis.nor();
            float spacing = Math.max(minimumSpacing, length / (eligible.size() - 1));
            var sorted = eligible.stream().sorted(Comparator.comparingDouble(member -> {
                var position = member.position();
                return axis.dot(position.x(), position.y());
            })).toList();
            for (int i = 0; i < sorted.size(); i++) {
                targets.put(sorted.get(i),
                    new Position(origin.x() + axis.x * spacing * i, origin.y() + axis.y * spacing * i));
            }
        } else {
            targets.put(eligible.getFirst(), new Position(pointer.x(), pointer.y()));
            int surrounding = eligible.size() - 1;
            float radius = surrounding <= 2 ? minimumSpacing
                : Math.max(minimumSpacing, (float) (minimumSpacing / (2 * Math.sin(Math.PI / surrounding))));
            for (int i = 0; i < surrounding; i++) {
                double angle = 2 * Math.PI * i / surrounding;
                targets.put(eligible.get(i + 1), new Position(pointer.x() + radius * (float) Math.cos(angle),
                    pointer.y() + radius * (float) Math.sin(angle)));
            }
        }
        return Collections.unmodifiableMap(targets);
    }
}
