package com.stonedch.frontierstories.module.movement;

@FunctionalInterface
public interface Travel {
    float speed();

    default void recordDistance(double distance) {
    }

    default void completeRoute() {
    }
}
