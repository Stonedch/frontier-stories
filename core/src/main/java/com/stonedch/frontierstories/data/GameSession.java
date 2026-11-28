package com.stonedch.frontierstories.data;

import com.stonedch.frontierstories.ecs.World;

public record GameSession(SessionRules rules, World world) {
}
