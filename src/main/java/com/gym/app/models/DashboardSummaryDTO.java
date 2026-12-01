package com.gym.app.models;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Immutable Data Transfer Object bundling the 4 Owner Dashboard KPI metrics
 * and categorized operational alerts returned by the dashboard service.
 */
public record DashboardSummaryDTO(
        int activeMembersCount,
        String activeMembersTrendBadge,
        String activeMembersSubtitle,
        int todayCheckInsCount,
        String todayCheckInsBadge,
        String todayCheckInsSubtitle,
        BigDecimal monthlyRevenueVnd,
        String monthlyRevenueBadge,
        String monthlyRevenueSubtitle,
        int operationalEquipmentCount,
        int totalEquipmentCount,
        String equipmentStatusBadge,
        String equipmentSubtitle,
        LocalDateTime refreshedAt,
        List<DashboardAlertDTO> alerts) {

    public DashboardSummaryDTO {
        if (activeMembersCount < 0) {
            throw new IllegalArgumentException("Active members count cannot be negative.");
        }
        if (todayCheckInsCount < 0) {
            throw new IllegalArgumentException("Today's check-ins count cannot be negative.");
        }
        monthlyRevenueVnd = Objects.requireNonNull(monthlyRevenueVnd, "Monthly revenue must not be null.");
        if (monthlyRevenueVnd.signum() < 0) {
            throw new IllegalArgumentException("Monthly revenue cannot be negative.");
        }
        if (operationalEquipmentCount < 0 || totalEquipmentCount < 0
                || operationalEquipmentCount > totalEquipmentCount) {
            throw new IllegalArgumentException("Invalid equipment operational counts.");
        }

        activeMembersTrendBadge = safeLabel(activeMembersTrendBadge, "Active");
        activeMembersSubtitle = safeLabel(activeMembersSubtitle, "Active gym memberships");
        todayCheckInsBadge = safeLabel(todayCheckInsBadge, "Today");
        todayCheckInsSubtitle = safeLabel(todayCheckInsSubtitle, "Member check-ins recorded today");
        monthlyRevenueBadge = safeLabel(monthlyRevenueBadge, "Collected");
        monthlyRevenueSubtitle = safeLabel(monthlyRevenueSubtitle, "Completed payments this month");
        equipmentStatusBadge = safeLabel(equipmentStatusBadge, "Tracked");
        equipmentSubtitle = safeLabel(equipmentSubtitle, "Gym floor equipment status");
        refreshedAt = Objects.requireNonNull(refreshedAt, "Refreshed timestamp must not be null.");
        alerts = alerts == null ? List.of() : List.copyOf(alerts);
    }

    private static String safeLabel(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }
}