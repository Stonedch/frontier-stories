package com.stonedch.frontierstories.features.movement;

@FunctionalInterface
public interface Travel {
    float speed();

    default void recordDistance(double distance) {
    }

    default void completeRoute() {
    }
}
