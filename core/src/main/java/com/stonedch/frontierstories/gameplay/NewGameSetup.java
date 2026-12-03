package com.stonedch.frontierstories.gameplay;

import com.stonedch.frontierstories.config.skills.UnitStatsSettings;
import com.stonedch.frontierstories.ecs.World;
import com.stonedch.frontierstories.module.movement.record.Position;
import com.stonedch.frontierstories.module.movement.system.MovementSystem;
import com.stonedch.frontierstories.module.squad.Squad;
import com.stonedch.frontierstories.module.time.GameClock;
import com.stonedch.frontierstories.module.time.config.GameClockSettings;
import com.stonedch.frontierstories.module.unit.Appearance;
import com.stonedch.frontierstories.module.unit.PersonalData;
import com.stonedch.frontierstories.module.unit.Species;
import com.stonedch.frontierstories.module.unit.Unit;
import com.stonedch.frontierstories.runtime.GameSession;
import com.stonedch.frontierstories.runtime.SessionRules;

import java.util.List;

public record NewGameSetup(SessionRules rules, List<StartingMember> squad) {
    private static final float MEMBER_SPACING = 48f;

    public NewGameSetup {
        squad = List.copyOf(squad);
    }

    public GameSession createSession(GameClockSettings clockSettings, UnitStatsSettings unitSettings) {
        var world = new World(new MovementSystem());
        var roster = new Squad();
        for (int index = 0; index < squad.size(); index++) {
            var member = squad.get(index);
            float x = (index - (squad.size() - 1) / 2f) * MEMBER_SPACING;
            roster.add(Unit.spawn(world, member.personalData(), member.species(), member.appearance(),
                new Position(x, 0f), member.spacewalkingLevel(), unitSettings));
        }
        if (!roster.members().isEmpty()) {
            roster.select(roster.members().getFirst());
        }
        return new GameSession(rules, world, roster, new GameClock(clockSettings));
    }

    public record StartingMember(PersonalData personalData, Species species, Appearance appearance,
                                 int spacewalkingLevel) {
        public StartingMember(PersonalData personalData, Species species, Appearance appearance) {
            this(personalData, species, appearance, 0);
        }
    }
}
