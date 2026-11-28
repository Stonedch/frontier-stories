package com.stonedch.frontierstories.data;

import com.stonedch.frontierstories.ecs.World;
import com.stonedch.frontierstories.ecs.component.Appearance;
import com.stonedch.frontierstories.ecs.component.PersonalData;
import com.stonedch.frontierstories.ecs.component.Species;
import com.stonedch.frontierstories.ecs.component.SquadSlot;

import java.util.List;

public record NewGameSetup(SessionRules rules, List<StartingMember> squad) {
    public NewGameSetup {
        squad = List.copyOf(squad);
    }

    public GameSession createSession() {
        var world = new World();
        for (var member : squad) {
            world.createEntity().add(member.personalData()).add(member.species()).add(member.appearance()).add(member.slot());
        }
        return new GameSession(rules, world);
    }

    public record StartingMember(PersonalData personalData, Species species, Appearance appearance, SquadSlot slot) {
    }
}
