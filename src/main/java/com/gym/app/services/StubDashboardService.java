package com.gym.app.services;

import java.time.LocalDate;
import java.util.List;

import com.gym.app.models.AlertItemDTO;
import com.gym.app.models.AlertItemDTO.Category;
import com.gym.app.models.AlertItemDTO.Severity;

public class StubDashboardService implements IDashboardService {

    @Override
    public List<AlertItemDTO> getActiveAlerts() {
        LocalDate today = LocalDate.now();

        return List.of(
                // MEMBERSHIP_EXPIRY
                new AlertItemDTO(
                        "ALT-1001",
                        Category.MEMBERSHIP_EXPIRY,
                        "MEM-1003",
                        "Expired Quarterly Membership",
                        "Le Thu Ha (MEM-1003) — Quarterly subscription expired 12 days ago; renewal follow-up required.",
                        today.minusDays(12),
                        Severity.OVERDUE),
                new AlertItemDTO(
                        "ALT-1002",
                        Category.MEMBERSHIP_EXPIRY,
                        "MEM-1002",
                        "Membership Expiring Soon",
                        "Tran Quoc Bao (MEM-1002) — Monthly membership expires in 5 days.",
                        today.plusDays(5),
                        Severity.WARNING),
                new AlertItemDTO(
                        "ALT-1003",
                        Category.MEMBERSHIP_EXPIRY,
                        "MEM-1006",
                        "Upcoming Quarterly Renewal",
                        "Do Hoang Nam (MEM-1006) — Quarterly plan due for renewal in 14 days.",
                        today.plusDays(14),
                        Severity.WARNING),

                // OUTSTANDING_FEE
                new AlertItemDTO(
                        "ALT-1004",
                        Category.OUTSTANDING_FEE,
                        "FEE-1002",
                        "Overdue Personal Training Fee",
                        "Tran Quoc Bao (MEM-1002) — 450,000 VND service fee is 5 days overdue.",
                        today.minusDays(5),
                        Severity.OVERDUE),
                new AlertItemDTO(
                        "ALT-1005",
                        Category.OUTSTANDING_FEE,
                        "FEE-1001",
                        "Unpaid Annual Membership Fee",
                        "Nguyen Minh Anh (MEM-1001) — 2,880,000 VND annual fee awaiting payment.",
                        today.plusDays(14),
                        Severity.WARNING),

                // EQUIPMENT_MAINTENANCE
                new AlertItemDTO(
                        "ALT-1006",
                        Category.EQUIPMENT_MAINTENANCE,
                        "EQP-1003",
                        "Overdue Pulley Cable Service",
                        "Dual Adjustable Pulley Cable (Zone C) — Left pulley cable fraying; scheduled service overdue by 5 days.",
                        today.minusDays(5),
                        Severity.OVERDUE),
                new AlertItemDTO(
                        "ALT-1007",
                        Category.EQUIPMENT_MAINTENANCE,
                        "EQP-1006",
                        "StepMill Brake Sensor Inspection",
                        "StairMaster Gauntlet StepMill (Zone A) — Intermittent brake sensor warning at level 12+; due today.",
                        today,
                        Severity.WARNING),
                new AlertItemDTO(
                        "ALT-1008",
                        Category.EQUIPMENT_MAINTENANCE,
                        "EQP-1005",
                        "Out-of-Service Leg Press Repair",
                        "45-Degree Plate-Loaded Leg Press (Zone B) — Guide bearing seized; technician repair scheduled in 3 days.",
                        today.plusDays(3),
                        Severity.WARNING));
    }
}