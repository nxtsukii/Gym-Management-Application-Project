package com.gym.app.domain;

import java.time.LocalDate;

public record EquipmentDraft(
        String equipmentName,
        String category,
        String location,
        LocalDate purchaseDate,
        String generalNotes,
        boolean maintenanceRequired,
        Integer maintenanceIntervalMonths) {

    public EquipmentDraft {
        equipmentName = requireText(equipmentName, "Equipment name");
        category = requireText(category, "Category");
        location = requireText(location, "Location");
        generalNotes = normalizeOptionalText(generalNotes);

        if (maintenanceRequired) {
            if (maintenanceIntervalMonths == null
                    || maintenanceIntervalMonths <= 0
                    || maintenanceIntervalMonths > 65_535) {
                throw new IllegalArgumentException(
                        "Maintenance interval must be between 1 and 65535 months when scheduled maintenance is enabled.");
            }
        } else if (maintenanceIntervalMonths != null) {
            throw new IllegalArgumentException(
                    "Maintenance interval must be omitted when scheduled maintenance is disabled.");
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
