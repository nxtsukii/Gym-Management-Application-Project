package com.gym.app.domain;

import java.time.LocalDate;
import java.util.Objects;

public record Equipment(
        long equipmentId,
        String equipmentName,
        String category,
        String location,
        LocalDate registeredOn,
        LocalDate purchaseDate,
        String generalNotes,
        boolean maintenanceRequired,
        Integer maintenanceIntervalMonths,
        LocalDate nextMaintenanceDate,
        LocalDate lastMaintenanceDate,
        MaintenanceStatus maintenanceStatus,
        boolean retired) {

    public enum MaintenanceStatus {
        OPERATING,
        UNDER_MAINTENANCE
    }

    public Equipment {
        if (equipmentId <= 0) {
            throw new IllegalArgumentException("Equipment ID must be positive.");
        }
        equipmentName = requireText(equipmentName, "Equipment name");
        category = requireText(category, "Category");
        location = requireText(location, "Location");
        registeredOn = Objects.requireNonNull(registeredOn, "Registration date must not be null.");
        generalNotes = normalizeOptionalText(generalNotes);
        maintenanceStatus = Objects.requireNonNull(
                maintenanceStatus, "Maintenance status must not be null.");

        if (maintenanceRequired) {
            if (maintenanceIntervalMonths == null
                    || maintenanceIntervalMonths <= 0
                    || maintenanceIntervalMonths > 65_535) {
                throw new IllegalArgumentException(
                        "Maintenance interval must be between 1 and 65535 months when scheduled maintenance is enabled.");
            }
            Objects.requireNonNull(
                    nextMaintenanceDate, "Next maintenance date is required when scheduled maintenance is enabled.");
            if (nextMaintenanceDate.isBefore(registeredOn)) {
                throw new IllegalArgumentException("Next maintenance date cannot precede registration.");
            }
        } else {
            if (maintenanceIntervalMonths != null || nextMaintenanceDate != null) {
                throw new IllegalArgumentException(
                        "Equipment without scheduled maintenance cannot have an interval or due date.");
            }
            if (maintenanceStatus != MaintenanceStatus.OPERATING) {
                throw new IllegalArgumentException(
                        "Equipment without scheduled maintenance cannot be set Under Maintenance.");
            }
        }
    }

    public MaintenanceStatus statusOn(LocalDate date) {
        Objects.requireNonNull(date, "Status date must not be null.");
        if (maintenanceRequired && !nextMaintenanceDate.isAfter(date)) {
            return MaintenanceStatus.UNDER_MAINTENANCE;
        }
        return maintenanceStatus;
    }

    public Equipment withStatusOn(LocalDate date) {
        return new Equipment(
                equipmentId,
                equipmentName,
                category,
                location,
                registeredOn,
                purchaseDate,
                generalNotes,
                maintenanceRequired,
                maintenanceIntervalMonths,
                nextMaintenanceDate,
                lastMaintenanceDate,
                statusOn(date),
                retired);
    }

    public boolean needsMaintenanceAlertOn(LocalDate date, int warningDays) {
        Objects.requireNonNull(date, "Alert date must not be null.");
        if (!maintenanceRequired || retired || warningDays < 0) {
            return false;
        }
        return maintenanceStatus == MaintenanceStatus.UNDER_MAINTENANCE
                || !nextMaintenanceDate.isAfter(date.plusDays(warningDays));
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
