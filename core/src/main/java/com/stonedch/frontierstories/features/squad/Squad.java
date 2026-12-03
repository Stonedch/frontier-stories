package com.stonedch.frontierstories.features.squad;

import com.stonedch.frontierstories.features.unit.Unit;

import java.util.ArrayList;
import java.util.List;

public final class Squad {
    private List<Unit> members = List.of();
    private List<Unit> selected = List.of();

    public void clear() {
        members = List.of();
        selected = List.of();
    }

    public List<Unit> members() {
        return members;
    }

    public List<Unit> selectedMembers() {
        return selected;
    }

    public boolean add(Unit member) {
        if (member == null || members.contains(member)) {
            return false;
        }
        var updated = new ArrayList<>(members);
        updated.add(member);
        members = List.copyOf(updated);
        return true;
    }

    public boolean dismiss(Unit member) {
        if (!members.contains(member)) {
            return false;
        }
        members = without(members, member);
        if (selected.contains(member)) {
            selected = without(selected, member);
        }
        return true;
    }

    public void select(Unit member) {
        if (members.contains(member)) {
            selected = List.of(member);
        }
    }

    public void selectMembers(List<Unit> selection, boolean extend) {
        var updated = extend ? new ArrayList<>(selected) : new ArrayList<Unit>();
        for (var member : selection) {
            if (members.contains(member) && !updated.contains(member)) {
                updated.add(member);
            }
        }
        selected = List.copyOf(updated);
    }

    public void toggle(Unit member) {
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

    private static List<Unit> without(List<Unit> entities, Unit member) {
        var updated = new ArrayList<>(entities);
        updated.remove(member);
        return List.copyOf(updated);
    }
}
