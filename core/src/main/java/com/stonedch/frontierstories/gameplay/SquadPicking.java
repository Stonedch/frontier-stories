package com.stonedch.frontierstories.gameplay;

import com.stonedch.frontierstories.features.squad.Squad;
import com.stonedch.frontierstories.features.unit.Unit;

import java.util.ArrayList;

public final class SquadPicking {
    private SquadPicking() {
    }

    public static boolean selectAt(Squad squad, float x, float y, float halfSize, boolean extend) {
        for (var member : squad.members().reversed()) {
            var position = member.position();
            if (position != null && Math.abs(x - position.x()) <= halfSize
                && Math.abs(y - position.y()) <= halfSize) {
                if (extend) {
                    squad.toggle(member);
                } else {
                    squad.select(member);
                }
                return true;
            }
        }
        return false;
    }

    public static void selectBox(Squad squad, float x1, float y1, float x2, float y2, float halfSize, boolean extend) {
        float left = Math.min(x1, x2);
        float right = Math.max(x1, x2);
        float top = Math.min(y1, y2);
        float bottom = Math.max(y1, y2);
        var enclosed = new ArrayList<Unit>();
        for (var member : squad.members()) {
            var position = member.position();
            if (position != null && position.x() + halfSize >= left && position.x() - halfSize <= right
                && position.y() + halfSize >= top && position.y() - halfSize <= bottom) {
                enclosed.add(member);
            }
        }
        squad.selectMembers(enclosed, extend);
    }
}
