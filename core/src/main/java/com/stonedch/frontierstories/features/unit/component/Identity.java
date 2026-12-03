package com.stonedch.frontierstories.features.unit.component;

import com.stonedch.frontierstories.ecs.Component;
import com.stonedch.frontierstories.features.unit.Appearance;
import com.stonedch.frontierstories.features.unit.PersonalData;
import com.stonedch.frontierstories.features.unit.Species;

import java.util.Objects;

public record Identity(PersonalData personalData, Species species, Appearance appearance) implements Component {
    public Identity {
        Objects.requireNonNull(personalData, "personalData");
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(appearance, "appearance");
    }
}
