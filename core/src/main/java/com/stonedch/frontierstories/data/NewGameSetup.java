package com.stonedch.frontierstories.data;

import com.stonedch.frontierstories.ecs.World;
import com.stonedch.frontierstories.ecs.component.Appearance;
import com.stonedch.frontierstories.ecs.component.Movement;
import com.stonedch.frontierstories.ecs.component.PersonalData;
import com.stonedch.frontierstories.ecs.component.Position;
import com.stonedch.frontierstories.ecs.component.Spacewalking;
import com.stonedch.frontierstories.ecs.component.Species;
import com.stonedch.frontierstories.ecs.component.UnitStats;

import java.util.List;

public record NewGameSetup(SessionRules rules, List<StartingMember> squad) {
    private static final float MEMBER_SPACING = 48f;

    public NewGameSetup {
        squad = List.copyOf(squad);
    }

    public GameSession createSession() {
        var world = new World();
        var session = new GameSession(rules, world);
        var roster = session.squad();
        for (int index = 0; index < squad.size(); index++) {
            var member = squad.get(index);
            float x = (index - (squad.size() - 1) / 2f) * MEMBER_SPACING;
            var entity = world.createEntity().add(member.personalData()).add(member.species()).add(member.appearance())
                .add(new Position(x, 0f)).add(new Movement()).add(UnitStats.DEFAULT)
                .add(new Spacewalking(member.spacewalkingLevel()));
            roster.add(entity);
        }
        if (!roster.members().isEmpty()) {
            roster.select(roster.members().getFirst());
        }
        return session;
    }

    public record StartingMember(PersonalData personalData, Species species, Appearance appearance,
                                 int spacewalkingLevel) {
        public StartingMember(PersonalData personalData, Species species, Appearance appearance) {
            this(personalData, species, appearance, 0);
        }
    }
}
