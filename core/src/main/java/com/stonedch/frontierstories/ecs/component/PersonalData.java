package com.stonedch.frontierstories.ecs.component;

public record PersonalData(String firstName, String lastName, String nickname) implements Component {
    public String displayName() {
        return nickname.isBlank() ? (firstName.strip() + " " + lastName.strip()).strip() : nickname.strip();
    }
}
