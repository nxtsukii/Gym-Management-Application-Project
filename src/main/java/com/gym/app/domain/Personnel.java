package com.gym.app.domain;

import java.util.Objects;

public record Personnel(
        long personnelId,
        String fullName,
        String phone,
        PersonnelType personnelType) {

    public enum PersonnelType {
        STAFF,
        PERSONAL_TRAINER
    }

    public Personnel {
        if (personnelId <= 0) {
            throw new IllegalArgumentException("Personnel ID must be positive.");
        }
        fullName = requireText(fullName, "Full name");
        phone = requireText(phone, "Phone");
        personnelType = Objects.requireNonNull(personnelType, "Personnel type must not be null.");
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank.");
        }
        return value.trim();
    }
}
