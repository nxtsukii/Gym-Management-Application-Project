package com.gym.app.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gym.app.domain.Equipment.MaintenanceStatus;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class EquipmentTest {
    @Test
    void scheduledEquipmentBecomesUnderMaintenanceOnDueDate() {
        LocalDate registeredOn = LocalDate.of(2026, 4, 10);
        LocalDate dueDate = LocalDate.of(2026, 7, 10);
        Equipment equipment = new Equipment(
                1,
                "Treadmill",
                "Cardio",
                "Floor A",
                registeredOn,
                registeredOn,
                null,
                true,
                3,
                dueDate,
                null,
                MaintenanceStatus.OPERATING,
                false);

        assertEquals(MaintenanceStatus.OPERATING, equipment.statusOn(dueDate.minusDays(1)));
        assertEquals(MaintenanceStatus.UNDER_MAINTENANCE, equipment.statusOn(dueDate));
        assertFalse(equipment.needsMaintenanceAlertOn(dueDate.minusDays(15), 14));
        assertTrue(equipment.needsMaintenanceAlertOn(dueDate.minusDays(14), 14));
        assertTrue(equipment.needsMaintenanceAlertOn(dueDate.plusDays(2), 14));
    }

    @Test
    void equipmentWithoutScheduledMaintenanceHasNoIntervalOrDueDate() {
        assertThrows(IllegalArgumentException.class, () -> new EquipmentDraft(
                "Dumbbell rack",
                "Strength",
                "Floor B",
                null,
                null,
                false,
                3));
    }

    @Test
    void equipmentWithoutScheduledMaintenanceCannotBeUnderMaintenance() {
        assertThrows(IllegalArgumentException.class, () -> new Equipment(
                1,
                "Dumbbell rack",
                "Strength",
                "Floor B",
                LocalDate.of(2026, 4, 10),
                null,
                null,
                false,
                null,
                null,
                null,
                MaintenanceStatus.UNDER_MAINTENANCE,
                false));
    }

    @Test
    void retiredEquipmentDoesNotGenerateMaintenanceAlerts() {
        Equipment equipment = new Equipment(
                1,
                "Treadmill",
                "Cardio",
                "Floor A",
                LocalDate.of(2026, 4, 10),
                null,
                null,
                true,
                3,
                LocalDate.of(2026, 4, 20),
                null,
                MaintenanceStatus.OPERATING,
                true);

        assertFalse(equipment.needsMaintenanceAlertOn(LocalDate.of(2026, 4, 10), 14));
    }
}
