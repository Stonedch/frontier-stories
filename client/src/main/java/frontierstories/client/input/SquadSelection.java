package frontierstories.client.input;

import frontierstories.client.presentation.systems.sprites.SpriteRegistry;
import frontierstories.common.components.SquadComponent;
import frontierstories.common.components.WorkComponent;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.SquadRoster;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class SquadSelection {
    private final SquadRoster roster;

    private int activeIndex;

    private final SpriteRegistry sprites;

    private final LinkedHashSet<Entity> selected = new LinkedHashSet<>();

    private final Set<Entity> view = Collections.unmodifiableSet(selected);

    public SquadSelection(SquadRoster roster, SpriteRegistry sprites) {
        this.roster = roster;
        this.sprites = sprites;
    }

    public SquadRoster roster() { return roster; }

    public SquadComponent active() {
        return roster.squads().get(activeIndex);
    }

    public void activate(SquadComponent squad) {
        int index = roster.squads().indexOf(squad);
        if (index < 0 || index == activeIndex) return;
        activeIndex = index;
        selected.clear();
    }

    public void cycleSquad(int step) {
        var squads = roster.squads();
        activate(squads.get(Math.floorMod(activeIndex + step, squads.size())));
    }

    public void delete(SquadComponent squad) {
        int index = roster.squads().indexOf(squad);
        if (index < 0 || !roster.canDelete()) return;
        roster.delete(squad);
        if (activeIndex == index) selected.clear();
        if (activeIndex > index || activeIndex == roster.squads().size()) activeIndex--;
    }

    public Entity primary() {
        return selected.isEmpty() ? null : selected.getLast();
    }

    public Set<Entity> members() {
        return view;
    }

    public boolean allWorking() {
        for (var unit : selected) {
            if (!WorkComponent.isEnabled(unit)) return false;
        }
        return !selected.isEmpty();
    }

    public void toggleWork() {
        boolean enabled = !allWorking();
        for (var unit : selected) {
            if (WorkComponent.isEnabled(unit) != enabled) unit.add(new WorkComponent(enabled));
        }
    }

    public boolean inActiveSquad(Entity entity) {
        return roster.owns(entity) && active().equals(entity.get(SquadComponent.class));
    }

    public void retain(List<Entity> visible) {
        selected.retainAll(visible);
    }

    public void cycle(List<Entity> visible, int step) {
        if (visible.isEmpty()) return;
        var current = primary();
        int index = current == null ? -1 : visible.indexOf(current);
        if (index < 0) {
            select(step > 0 ? visible.getFirst() : visible.getLast(), false);
        } else {
            select(visible.get(Math.floorMod(index + step, visible.size())), false);
        }
    }

    public void toggleAll(List<Entity> visible) {
        if (selected.containsAll(visible)) selected.clear();
        else selected.addAll(visible);
    }

    public void select(Entity member, boolean extend) {
        if (!inActiveSquad(member)) return;
        if (!extend) selected.clear();
        if (!selected.add(member)) selected.remove(member);
    }

    void selectWorld(Iterable<Entity> entities, float x, float y, float endX, float endY,
                     boolean box, boolean extend) {
        if (box && !extend) selected.clear();
        float left = Math.min(x, endX);
        float right = Math.max(x, endX);
        float top = Math.min(y, endY);
        float bottom = Math.max(y, endY);
        Entity hit = null;
        for (var member : entities) {
            if (!inActiveSquad(member)) continue;
            if (!sprites.intersects(member, left, top, right, bottom)) continue;
            if (box) selected.add(member);
            else hit = member; // Last drawn member is on top.
        }
        if (hit != null) select(hit, extend);
        else if (!box && !extend) selected.clear();
    }
}
