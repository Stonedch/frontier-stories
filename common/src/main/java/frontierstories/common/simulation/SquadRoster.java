package frontierstories.common.simulation;

import frontierstories.common.components.MovementComponent;
import frontierstories.common.components.OwnerComponent;
import frontierstories.common.components.SquadComponent;
import frontierstories.common.config.SquadSettings;
import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;
import frontierstories.common.ecs.EntityRegistry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class SquadRoster {
    record RosterPosition(long order) implements Component { }

    private static final Comparator<Entity> ORDER = Comparator.comparingLong(unit -> {
        var position = unit.get(RosterPosition.class);
        return position == null ? Long.MAX_VALUE : position.order();
    });

    private long nextPosition;

    private final EntityRegistry entities;

    private final UUID playerId;

    private final SquadSettings settings = new SquadSettings();

    private final List<SquadComponent> squads = new ArrayList<>();

    private final List<SquadComponent> view = Collections.unmodifiableList(squads);

    private int revision;

    public SquadRoster(EntityRegistry entities, UUID playerId) {
        this.entities = entities;
        this.playerId = playerId;
        while (squads.size() < settings.minimum) create();
    }

    void restore(List<SquadComponent> saved) {
        squads.clear();
        squads.addAll(saved);
        for (var entity : entities.entities()) {
            var position = entity.get(RosterPosition.class);
            if (position != null) nextPosition = Math.max(nextPosition, position.order() + 1);
        }
        revision++;
    }

    public UUID playerId() { return playerId; }

    public List<SquadComponent> squads() { return view; }

    public int revision() { return revision; }

    public int capacity() { return settings.capacity; }

    public int maximum() { return settings.maximum; }

    public boolean canCreate() { return squads.size() < settings.maximum; }

    public boolean canDelete() { return squads.size() > settings.minimum; }

    public boolean owns(Entity unit) {
        var owner = unit.get(OwnerComponent.class);
        return owner != null && playerId.equals(owner.playerId()) && entities.contains(unit);
    }

    public void collectUnits(List<Entity> result, SquadComponent active) {
        result.clear();
        for (var unit : entities.entities()) if (owns(unit)) result.add(unit);
        result.sort(Comparator.comparingInt((Entity unit) -> {
            var squad = unit.get(SquadComponent.class);
            if (squad == null) return squads.size();
            return active.equals(squad) ? -1 : squads.indexOf(squad);
        }).thenComparing(ORDER));
    }

    public void collectMembers(SquadComponent squad, List<Entity> result) {
        result.clear();
        for (var unit : entities.entities()) {
            if (owns(unit) && squad.equals(unit.get(SquadComponent.class))) result.add(unit);
        }
        result.sort(ORDER);
    }

    public void move(Entity unit, int step) {
        var squad = unit.get(SquadComponent.class);
        if (!owns(unit) || !squads.contains(squad) || (step != -1 && step != 1)) return;
        var members = new ArrayList<Entity>();
        collectMembers(squad, members);
        int index = members.indexOf(unit);
        int target = index + step;
        if (target < 0 || target >= members.size()) return;
        Collections.swap(members, index, target);
        for (var member : members) member.add(new RosterPosition(nextPosition++));
        revision++;
    }

    public int size(SquadComponent squad) {
        int count = 0;
        for (var unit : entities.entities()) {
            if (owns(unit) && squad.equals(unit.get(SquadComponent.class))) count++;
        }
        return count;
    }

    public SquadComponent create() {
        if (!canCreate()) throw new IllegalStateException("Squad limit reached");
        var squad = new SquadComponent(UUID.randomUUID(), playerId);
        squads.add(squad);
        revision++;
        return squad;
    }

    public void rename(SquadComponent squad, String name) {
        int index = squads.indexOf(squad);
        if (index < 0 || name.isBlank()) return;
        var updated = new SquadComponent(squad.squadId(), playerId, name.strip());
        squads.set(index, updated);
        for (var unit : entities.entities()) {
            if (owns(unit) && squad.equals(unit.get(SquadComponent.class))) unit.add(updated);
        }
        revision++;
    }

    public void delete(SquadComponent squad) {
        if (!canDelete() || !squads.remove(squad)) return;
        for (var unit : entities.entities()) {
            if (owns(unit) && squad.equals(unit.get(SquadComponent.class))) {
                unit.remove(SquadComponent.class);
                unit.remove(RosterPosition.class);
            }
        }
        revision++;
    }

    public boolean recruit(Entity unit, SquadComponent destination) {
        if (!entities.contains(unit) || unit.get(OwnerComponent.class) != null
                || !squads.contains(destination) || size(destination) >= capacity()) return false;
        unit.add(new OwnerComponent(playerId));
        return assign(unit, destination);
    }

    public boolean assign(Entity unit, SquadComponent destination) {
        if (!owns(unit) || !squads.contains(destination)) return false;
        if (destination.equals(unit.get(SquadComponent.class))) return true;
        if (size(destination) >= capacity()) return false;
        unit.add(destination).add(new RosterPosition(nextPosition++));
        revision++;
        return true;
    }

    public void dismiss(Entity unit) {
        if (!owns(unit) || !squads.contains(unit.get(SquadComponent.class))) return;
        unit.remove(SquadComponent.class);
        unit.remove(RosterPosition.class);
        unit.remove(OwnerComponent.class);
        var motion = unit.get(MovementComponent.class);
        if (motion != null) unit.add(new MovementComponent(motion.groundSpeed(), motion.spaceSpeed()));
        revision++;
    }
}
