package com.gym.app.services;

import java.util.List;

import com.gym.app.models.AlertItemDTO;

/** Service boundary for retrieving actionable owner-dashboard alerts. */
public interface IDashboardService {

    List<AlertItemDTO> getActiveAlerts() throws java.sql.SQLException;
}