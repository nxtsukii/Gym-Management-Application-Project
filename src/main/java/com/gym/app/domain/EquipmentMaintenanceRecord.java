package com.gym.app.domain;

import java.time.LocalDate;

public record EquipmentMaintenanceRecord(
        long maintenanceRecordId,
        long equipmentId,
        LocalDate completedOn,
        String notes) {

    public EquipmentMaintenanceRecord {
        if (maintenanceRecordId <= 0) {
            throw new IllegalArgumentException("Maintenance record ID must be positive.");
        }
        if (equipmentId <= 0) {
            throw new IllegalArgumentException("Equipment ID must be positive.");
        }
        if (completedOn == null) {
            throw new IllegalArgumentException("Maintenance completion date must not be null.");
        }
        if (notes == null || notes.isBlank()) {
            throw new IllegalArgumentException("Maintenance notes must not be null or blank.");
        }
        notes = notes.trim();
    }
}
