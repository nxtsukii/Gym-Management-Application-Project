package com.gym.app.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gym.app.database.DatabaseConnection;
import com.gym.app.domain.Equipment;
import com.gym.app.domain.EquipmentDraft;
import com.gym.app.services.EquipmentService;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

@EnabledIfSystemProperty(named = "gym.db.integration", matches = "true")
class JdbcEquipmentRepositoryIntegrationTest {
    @Test
    void createsCompletesAndRetiresScheduledEquipment() throws SQLException {
        EquipmentService service = serviceForTestDatabase();
        String uniqueName = "Repository Equipment " + UUID.randomUUID();
        LocalDate today = LocalDate.now();
        Equipment created = service.createEquipment(new EquipmentDraft(
                uniqueName,
                "Cardio",
                "Integration Test",
                today,
                "JDBC integration test",
                true,
                3));

        assertTrue(created.equipmentId() > 0);
        assertEquals(today.plusMonths(3), created.nextMaintenanceDate());
        assertEquals(
                uniqueName,
                service.findEquipmentById(created.equipmentId())
                        .orElseThrow(() -> new AssertionError("Created equipment was not found."))
                        .equipmentName());

        try {
            service.completeMaintenance(
                    created.equipmentId(), today, "Integration service", null);
            assertEquals(
                    today.plusMonths(3),
                    service.findEquipmentById(created.equipmentId())
                            .orElseThrow()
                            .nextMaintenanceDate());
            assertEquals(1, service.findMaintenanceHistory(created.equipmentId()).size());
        } finally {
            service.retireEquipment(created.equipmentId());
        }

        assertFalse(service.findAllActiveEquipment().stream()
                .anyMatch(item -> item.equipmentId() == created.equipmentId()));
    }

    @Test
    void unscheduledEquipmentCannotBeMarkedUnderMaintenance() throws SQLException {
        EquipmentService service = serviceForTestDatabase();
        Equipment created = service.createEquipment(new EquipmentDraft(
                "Repository Unscheduled " + UUID.randomUUID(),
                "Strength",
                "Integration Test",
                null,
                null,
                false,
                null));
        try {
            assertThrows(
                    IllegalStateException.class,
                    () -> service.markUnderMaintenance(created.equipmentId()));
        } finally {
            service.retireEquipment(created.equipmentId());
        }
    }

    private static EquipmentService serviceForTestDatabase() {
        String databaseUrl = System.getenv("GYM_DB_URL");
        assertTrue(
                databaseUrl != null
                        && databaseUrl.startsWith("jdbc:mysql://127.0.0.1:3306/gym_management_test"),
                "Integration tests may only write to gym_management_test.");
        return new EquipmentService(
                new JdbcEquipmentRepository(new DatabaseConnection()));
    }
}
