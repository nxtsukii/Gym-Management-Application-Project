package com.gym.app.services;

import java.util.List;

import com.gym.app.models.AlertItemDTO;

/**
 * Service boundary for retrieving actionable operational alerts for the Owner
 * Dashboard.
 * Isolates alert aggregation so the Backend only needs to return the 3 required
 * alert lists
 * (MEMBERSHIP_EXPIRY, OUTSTANDING_FEE, EQUIPMENT_MAINTENANCE) without exposing
 * SQL or JDBC details.
 */
public interface IDashboardService {

    /**
     * Fetches all currently active alerts across Membership Expiry, Outstanding
     * Fees and Equipment Maintenance.
     */
    List<AlertItemDTO> getActiveAlerts();
}