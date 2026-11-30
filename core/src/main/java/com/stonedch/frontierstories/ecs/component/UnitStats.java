package com.stonedch.frontierstories.ecs.component;

import com.stonedch.frontierstories.config.SettingsLoader;

public record UnitStats(float spaceSpeed) implements Component {
    public static final UnitStats DEFAULT = new UnitStats(SettingsLoader.getInstance().unitStats.spaceWalking.baseSpeed());

    public UnitStats {
        if (!(spaceSpeed >= 1f && spaceSpeed <= 512f)) {
            throw new IllegalArgumentException("Space speed must be between 1 and 512");
        }
    }

    public float spaceSpeed(Spacewalking skill) {
        return skill == null ? spaceSpeed : spaceSpeed + skill.speedBonus();
    }
}
