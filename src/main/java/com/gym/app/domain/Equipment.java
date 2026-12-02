package com.gym.app.domain;

import java.util.Objects;

public record Equipment(
        long equipmentId,
        String equipmentName,
        Condition equipmentCondition,
        MaintenanceStatus maintenanceStatus,
        String maintenanceNote) {

    public enum Condition {
        GOOD,
        FAIR,
        POOR
    }

    public enum MaintenanceStatus {
        OK,
        NEEDS_MAINTENANCE,
        UNDER_MAINTENANCE
    }

    public Equipment {
        if (equipmentId <= 0) {
            throw new IllegalArgumentException("Equipment ID must be positive.");
        }
        equipmentName = requireText(equipmentName, "Equipment name");
        equipmentCondition = Objects.requireNonNull(
                equipmentCondition, "Equipment condition must not be null.");
        maintenanceStatus = Objects.requireNonNull(
                maintenanceStatus, "Maintenance status must not be null.");
        if (maintenanceNote != null) {
            maintenanceNote = maintenanceNote.trim();
        }
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank.");
        }
        return value.trim();
    }
}
