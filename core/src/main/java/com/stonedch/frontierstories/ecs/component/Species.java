package com.stonedch.frontierstories.ecs.component;

import com.stonedch.frontierstories.data.prototype.RacePrototype;
import com.stonedch.frontierstories.data.prototype.SexPrototype;

public record Species(RacePrototype race, SexPrototype sex) implements Component {
}
