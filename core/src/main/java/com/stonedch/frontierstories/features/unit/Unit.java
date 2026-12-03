package com.stonedch.frontierstories.features.unit;

import com.stonedch.frontierstories.config.skills.UnitStatsSettings;
import com.stonedch.frontierstories.ecs.Entity;
import com.stonedch.frontierstories.ecs.World;
import com.stonedch.frontierstories.features.movement.MovementHandler;
import com.stonedch.frontierstories.features.movement.record.Position;
import com.stonedch.frontierstories.features.movement.Travel;
import com.stonedch.frontierstories.features.unit.component.Identity;
import com.stonedch.frontierstories.features.unit.component.Spacewalking;
import com.stonedch.frontierstories.features.unit.component.UnitStats;

import java.util.Objects;

public final class Unit {
    private final Entity entity;
    private final MovementHandler body;
    private final Spacewalking skill;
    private final UnitStats stats;

    private Unit(Entity entity, MovementHandler body, Spacewalking skill, UnitStats stats) {
        this.entity = entity;
        this.body = body;
        this.skill = skill;
        this.stats = stats;
    }

    public static Unit spawn(World world, PersonalData personalData, Species species, Appearance appearance,
                             Position position, int startingLevel, UnitStatsSettings settings) {
        Objects.requireNonNull(position, "position");
        var identity = new Identity(personalData, species, appearance);
        var skill = new Spacewalking(startingLevel, settings);
        var stats = new UnitStats(settings.spaceWalking.baseSpeed());
        var entity = world.createEntity().add(identity).add(skill).add(stats);
        var body = MovementHandler.attach(entity, position, new UnitTravel(stats, skill));
        return new Unit(entity, body, skill, stats);
    }

    public Position position() {
        return body.position();
    }

    public Position target() {
        return body.target();
    }

    public boolean orderMove(Position target) {
        return body.orderMove(target);
    }

    public PersonalData personalData() {
        return entity.get(Identity.class).personalData();
    }

    public Species species() {
        return entity.get(Identity.class).species();
    }

    public Appearance appearance() {
        return entity.get(Identity.class).appearance();
    }

    public void rename(String nickname) {
        var identity = entity.get(Identity.class);
        var existing = identity.personalData();
        entity.add(new Identity(new PersonalData(existing.firstName(), existing.lastName(), nickname),
            identity.species(), identity.appearance()));
    }

    public TravelStats travelStats() {
        return new TravelStats(stats.spaceSpeed(skill), skill.level(), skill.experience(), skill.experienceRequired(),
            skill.isMaxLevel());
    }

    public record TravelStats(float speed, int level, long experience, long experienceRequired, boolean maxLevel) {
    }

    private record UnitTravel(UnitStats stats, Spacewalking skill) implements Travel {
        @Override
        public float speed() {
            return stats.spaceSpeed(skill);
        }

        @Override
        public void recordDistance(double distance) {
            skill.recordTravel(distance);
        }

        @Override
        public void completeRoute() {
            skill.completeRoute();
        }
    }
}
