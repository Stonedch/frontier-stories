package com.stonedch.frontierstories.module.unit.component;

import com.stonedch.frontierstories.ecs.Component;
import com.stonedch.frontierstories.module.unit.Appearance;
import com.stonedch.frontierstories.module.unit.PersonalData;
import com.stonedch.frontierstories.module.unit.Species;

import java.util.Objects;

public record Identity(PersonalData personalData, Species species, Appearance appearance) implements Component {
    public Identity {
        Objects.requireNonNull(personalData, "personalData");
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(appearance, "appearance");
    }
}
