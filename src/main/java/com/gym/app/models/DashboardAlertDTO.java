package com.gym.app.models;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Immutable Data Transfer Object representing a categorized operational alert
 * or notification displayed on the Owner Dashboard.
 */
public record DashboardAlertDTO(
        String alertId,
        Category category,
        Severity severity,
        String title,
        String description,
        String referenceCode,
        LocalDate dueDate) {

    public enum Category {
        MEMBERSHIP_EXPIRY("Membership Expiry"),
        PAYMENT_OVERDUE("Overdue Payment"),
        EQUIPMENT_MAINTENANCE("Equipment Maintenance"),
        OPERATIONAL_NOTICE("Operational Notice");

        private final String displayName;

        Category(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum Severity {
        CRITICAL("Critical", 1),
        WARNING("Warning", 2),
        INFO("Info", 3);

        private final String displayName;
        private final int sortPriority;

        Severity(String displayName, int sortPriority) {
            this.displayName = displayName;
            this.sortPriority = sortPriority;
        }

        public String getDisplayName() {
            return displayName;
        }

        public int getSortPriority() {
            return sortPriority;
        }
    }

    public DashboardAlertDTO {
        alertId = requireText(alertId, "Alert ID");
        category = Objects.requireNonNull(category, "Alert category must not be null.");
        severity = Objects.requireNonNull(severity, "Alert severity must not be null.");
        title = requireText(title, "Alert title");
        description = requireText(description, "Alert description");
        referenceCode = optionalText(referenceCode);
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank.");
        }
        return value.trim();
    }

    private static String optionalText(String value) {
        return (value == null || value.isBlank()) ? "-" : value.trim();
    }
}