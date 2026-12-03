package com.stonedch.frontierstories.gameplay;

import com.stonedch.frontierstories.config.skills.UnitStatsSettings;
import com.stonedch.frontierstories.data.prototype.RacePrototype;
import com.stonedch.frontierstories.data.prototype.SexPrototype;
import com.stonedch.frontierstories.features.unit.Appearance;
import com.stonedch.frontierstories.features.unit.PersonalData;
import com.stonedch.frontierstories.features.unit.Species;
import com.stonedch.frontierstories.gameplay.NewGameSetup.StartingMember;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

public final class SquadDraft {
    public static final int MIN_SIZE = 75;
    public static final int MAX_SIZE = 125;
    public static final int SIZE_STEP = 5;
    private static final int RESERVE_COUNT = 5;

    private final List<Member> members = new ArrayList<>();
    private final List<Member> reserves = new ArrayList<>();
    private final List<RacePrototype> races;
    private final Map<RacePrototype, List<SexPrototype>> sexesByRace = new HashMap<>();

    private final Function<String, String> translateName;
    private final UnitStatsSettings unitStats;

    public SquadDraft(int size, List<RacePrototype> races, List<SexPrototype> sexes,
                      Function<String, String> translateName, UnitStatsSettings unitStats) {
        if (size < 1) {
            throw new IllegalArgumentException("Squad size must be positive");
        }
        this.races = List.copyOf(races);
        this.translateName = translateName;
        this.unitStats = unitStats;
        var sexesById = new HashMap<String, SexPrototype>();
        for (var sex : sexes) {
            sexesById.put(sex.id(), sex);
        }
        for (var race : this.races) {
            if (race.sexes().isEmpty()) {
                throw new IllegalArgumentException("No sex prototypes available for race: " + race.id());
            }
            var available = new ArrayList<SexPrototype>();
            for (String id : race.sexes()) {
                var sex = sexesById.get(id);
                if (sex == null || available.contains(sex)) {
                    throw new IllegalArgumentException("Unknown or duplicate sex for race " + race.id() + ": " + id);
                }
                available.add(sex);
            }
            sexesByRace.put(race, List.copyOf(available));
        }
        for (int index = 0; index < size; index++) {
            members.add(createMember(false));
        }
        for (int index = 0; index < RESERVE_COUNT; index++) {
            reserves.add(createMember(true));
        }
    }

    public List<StartingMember> snapshot() {
        var squad = new ArrayList<StartingMember>(members.size());
        for (var member : members) {
            squad.add(member.snapshot());
        }
        return List.copyOf(squad);
    }

    public List<Member> members() {
        return List.copyOf(members);
    }

    public List<RacePrototype> races() {
        return races;
    }

    public List<SexPrototype> sexes(RacePrototype race) {
        return sexesByRace.get(race);
    }

    public void changeRace(Member member, RacePrototype race) {
        requireMember(member);
        if (!race.equals(member.race())) {
            member.race = race;
            member.skin = race.defaultSkin();
            member.eyes = race.defaultEyes();
        }
        var compatible = sexes(race);
        if (member.sex == null || !compatible.contains(member.sex)) {
            member.sex = compatible.getFirst();
        }
    }

    public void changeSex(Member member, SexPrototype sex) {
        requireMember(member);
        if (sexes(member.race()).contains(sex)) {
            member.sex = sex;
        }
    }

    public List<Member> reserves() {
        return List.copyOf(reserves);
    }

    public Member member(int index) {
        return members.get(index);
    }

    public Member reserve(int index) {
        return reserves.get(index);
    }

    public void swap(int member, int reserve) {
        reserves.set(reserve, members.set(member, reserves.get(reserve)));
    }

    public void moveReserve(int from, int to) {
        reserves.add(to, reserves.remove(from));
    }

    public void setFirstName(Member member, String value) {
        requireMember(member);
        member.firstName = value;
    }

    public void setLastName(Member member, String value) {
        requireMember(member);
        member.lastName = value;
    }

    public void setNickname(Member member, String value) {
        requireMember(member);
        member.nickname = value;
    }

    public void setSkin(Member member, String value) {
        requireMember(member);
        member.skin = value;
    }

    public void setEyes(Member member, String value) {
        requireMember(member);
        member.eyes = value;
    }

    public void setHeight(Member member, int value) {
        requireMember(member);
        member.height = Math.clamp(value, MIN_SIZE, MAX_SIZE);
    }

    public void setWidth(Member member, int value) {
        requireMember(member);
        member.width = Math.clamp(value, MIN_SIZE, MAX_SIZE);
    }

    public void changeSpacewalkingLevel(Member member, int delta) {
        requireMember(member);
        member.spacewalkingLevel = Math.clamp((long) member.spacewalkingLevel + delta, 0,
            unitStats.startingLevelLimit());
    }

    private void requireMember(Member member) {
        if (member.owner != this) {
            throw new IllegalArgumentException("Member belongs to another draft");
        }
    }

    public void reroll(Member member) {
        requireMember(member);
        var previousSex = member.sex();
        var alternatives = races.stream().filter(race -> !race.equals(member.race())).toList();
        if (!alternatives.isEmpty()) {
            changeRace(member, pick(alternatives));
        }
        var otherSexes = sexes(member.race()).stream().filter(sex -> !sex.equals(previousSex)).toList();
        if (!otherSexes.isEmpty()) {
            member.sex = pick(otherSexes);
        }
        randomizeAppearanceAndNames(member);
    }

    private void randomizeAppearanceAndNames(Member member) {
        rerollName(member, true);
        rerollName(member, false);
        member.nickname = "";
        member.skin = pick(member.race().skinColors());
        member.eyes = pick(member.race().eyeColors());
        member.height = 100;
        member.width = 100;
    }

    public void rerollName(Member member, boolean first) {
        requireMember(member);
        var names = first ? member.race().firstNames() : member.race().lastNames();
        if (first) {
            member.firstName = pickName(names, true, member.firstName);
        } else {
            member.lastName = pickName(names, false, member.lastName);
        }
    }

    private Member createMember(boolean randomAppearance) {
        var member = new Member(this);
        changeRace(member, randomAppearance ? pick(races) : races.getFirst());
        if (randomAppearance) {
            member.sex = pick(sexes(member.race()));
            randomizeAppearanceAndNames(member);
        } else {
            rerollName(member, true);
            rerollName(member, false);
        }
        return member;
    }

    private String pickName(List<String> keys, boolean first, String current) {
        var available = new ArrayList<>(keys.stream().map(translateName).distinct().toList());
        for (var roster : List.of(members, reserves)) {
            for (var member : roster) {
                available.remove(first ? member.firstName : member.lastName);
            }
        }
        available.remove(current);
        return available.isEmpty() ? current : pick(available);
    }

    private static <T> T pick(List<T> values) {
        return values.get(ThreadLocalRandom.current().nextInt(values.size()));
    }

    public static final class Member {
        private String firstName = "";
        private String lastName = "";
        private String nickname = "";
        private String skin;
        private String eyes;
        private int height = 100;
        private int width = 100;
        private int spacewalkingLevel;
        private SexPrototype sex;
        private RacePrototype race;

        private final SquadDraft owner;

        private Member(SquadDraft owner) {
            this.owner = owner;
        }

        public String firstName() {
            return firstName;
        }

        public String lastName() {
            return lastName;
        }

        public String nickname() {
            return nickname;
        }

        public String skin() {
            return skin;
        }

        public String eyes() {
            return eyes;
        }

        public int height() {
            return height;
        }

        public int width() {
            return width;
        }

        public int spacewalkingLevel() {
            return spacewalkingLevel;
        }

        public RacePrototype race() {
            return race;
        }

        public SexPrototype sex() {
            return sex;
        }

        private StartingMember snapshot() {
            return new StartingMember(new PersonalData(firstName, lastName, nickname), new Species(race, sex),
                new Appearance(skin, eyes, width, height), spacewalkingLevel);
        }

        public String displayName() {
            return nickname.isBlank() ? (firstName.strip() + " " + lastName.strip()).strip() : nickname.strip();
        }
    }
}
