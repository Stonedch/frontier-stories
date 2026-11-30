package com.stonedch.frontierstories.data;

import com.stonedch.frontierstories.ecs.Entity;
import com.stonedch.frontierstories.ecs.World;

import java.util.ArrayList;
import java.util.List;

public final class Squad {
    private final World world;
    private List<Entity> members = List.of();
    private List<Entity> selected = List.of();

    Squad(World world) {
        this.world = world;
        world.onEntityRemoved(this::remove);
    }

    public List<Entity> members() {
        return members;
    }

    public List<Entity> selectedMembers() {
        return selected;
    }

    public boolean add(Entity member) {
        if (!world.contains(member) || members.contains(member)) {
            return false;
        }
        var updated = new ArrayList<>(members);
        updated.add(member);
        members = List.copyOf(updated);
        return true;
    }

    public boolean remove(Entity member) {
        if (!members.contains(member)) {
            return false;
        }
        members = without(members, member);
        if (selected.contains(member)) {
            selected = without(selected, member);
        }
        return true;
    }

    public void select(Entity member) {
        if (members.contains(member)) {
            selected = List.of(member);
        }
    }

    public void selectMembers(List<Entity> selection, boolean extend) {
        var updated = extend ? new ArrayList<>(selected) : new ArrayList<Entity>();
        for (var member : selection) {
            if (members.contains(member) && !updated.contains(member)) {
                updated.add(member);
            }
        }
        selected = List.copyOf(updated);
    }

    public void toggle(Entity member) {
        if (!members.contains(member)) {
            return;
        }
        if (selected.contains(member)) {
            selected = without(selected, member);
        } else {
            var updated = new ArrayList<>(selected);
            updated.add(member);
            selected = List.copyOf(updated);
        }
    }

    private static List<Entity> without(List<Entity> entities, Entity member) {
        var updated = new ArrayList<>(entities);
        updated.remove(member);
        return List.copyOf(updated);
    }
}
