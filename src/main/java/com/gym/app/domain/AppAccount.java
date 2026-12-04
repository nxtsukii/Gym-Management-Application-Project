package com.gym.app.domain;

import java.util.Objects;

public record AppAccount(
        long accountId,
        String username,
        String passwordHash,
        Role role) {

    public enum Role {
        OWNER,
        STAFF
    }

    public AppAccount {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Account ID must be positive.");
        }
        username = requireText(username, "Username");
        passwordHash = requireText(passwordHash, "Password hash");
        role = Objects.requireNonNull(role, "Account role must not be null.");
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank.");
        }
        return value.trim();
    }
}
