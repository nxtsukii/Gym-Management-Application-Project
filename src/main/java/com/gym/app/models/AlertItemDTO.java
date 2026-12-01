package com.gym.app.models;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Minimal Data Transfer Object representing an actionable operational alert
 * displayed on the Gym Owner Dashboard (Use Case: View Dashboard and Alerts).
 */
public record AlertItemDTO(
        String alertId,
        Category category,
        String targetId,
        String title,
        String detailText,
        LocalDate dueDate,
        Severity severity) {

    public enum Category {
        MEMBERSHIP_EXPIRY("Membership Expiry"),
        OUTSTANDING_FEE("Outstanding Fee"),
        EQUIPMENT_MAINTENANCE("Equipment Maintenance");

        private final String displayName;

        Category(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum Severity {
        WARNING("Warning"),
        OVERDUE("Overdue");

        private final String displayName;

        Severity(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public AlertItemDTO {
        alertId = requireText(alertId, "Alert ID");
        category = Objects.requireNonNull(category, "Alert category must not be null.");
        targetId = requireText(targetId, "Target ID");
        title = requireText(title, "Alert title");
        detailText = detailText == null ? "" : detailText.trim();
        dueDate = Objects.requireNonNull(dueDate, "Due date must not be null.");
        severity = Objects.requireNonNull(severity, "Severity must not be null.");
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank.");
        }
        return value.trim();
    }
}