package com.stonedch.frontierstories.features.unit.component;

import com.stonedch.frontierstories.ecs.Component;
public record UnitStats(float spaceSpeed) implements Component {
    public UnitStats {
        if (!(spaceSpeed >= 1f && spaceSpeed <= 512f)) {
            throw new IllegalArgumentException("Space speed must be between 1 and 512");
        }
    }

    public float spaceSpeed(Spacewalking skill) {
        return skill == null ? spaceSpeed : spaceSpeed + skill.speedBonus();
    }
}
