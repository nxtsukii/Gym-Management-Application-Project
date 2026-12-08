package com.gym.app.domain;

import java.util.Objects;

public record Personnel(
        long personnelId,
        String fullName,
        String phone,
        String email,
        PersonnelType personnelType,
        PersonnelStatus status,
        String staffShift,
        String trainerSpecialty) {

    public enum PersonnelType {
        STAFF,
        PERSONAL_TRAINER
    }

    public enum PersonnelStatus {
        ACTIVE,
        ON_LEAVE,
        INACTIVE
    }

    public Personnel {
        if (personnelId <= 0) {
            throw new IllegalArgumentException("Personnel ID must be positive.");
        }
        fullName = requireText(fullName, "Full name");
        phone = requireText(phone, "Phone");
        email = normalizeOptionalText(email);
        personnelType = Objects.requireNonNull(
                personnelType, "Personnel type must not be null.");
        status = Objects.requireNonNull(status, "Personnel status must not be null.");
        staffShift = normalizeOptionalText(staffShift);
        trainerSpecialty = normalizeOptionalText(trainerSpecialty);

        if (personnelType == PersonnelType.STAFF && trainerSpecialty != null) {
            throw new IllegalArgumentException("Staff records cannot include a trainer specialty.");
        }
        if (personnelType == PersonnelType.PERSONAL_TRAINER && staffShift != null) {
            throw new IllegalArgumentException("Personal trainer records cannot include a staff shift.");
        }
    }

    private static String normalizeOptionalText(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank.");
        }
        return value.trim();
    }
}
