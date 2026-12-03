package com.stonedch.frontierstories.module.unit;

public record PersonalData(String firstName, String lastName, String nickname) {
    public String displayName() {
        return nickname.isBlank() ? (firstName.strip() + " " + lastName.strip()).strip() : nickname.strip();
    }
}
