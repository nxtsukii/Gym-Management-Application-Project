package com.gym.app.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gym.app.database.DatabaseConnection;
import com.gym.app.domain.Personnel;
import com.gym.app.domain.Personnel.PersonnelStatus;
import com.gym.app.domain.Personnel.PersonnelType;
import com.gym.app.domain.PersonnelDraft;
import com.gym.app.services.PersonnelService;
import java.sql.SQLException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

@EnabledIfSystemProperty(named = "gym.db.integration", matches = "true")
class JdbcPersonnelRepositoryIntegrationTest {
    @Test
    void createsUpdatesAndDeletesPersonnel() throws SQLException {
        PersonnelService service = serviceForTestDatabase();
        String fullName = "Repository Personnel " + UUID.randomUUID();
        Personnel created = service.createPersonnel(new PersonnelDraft(
                fullName,
                "T" + UUID.randomUUID().toString().substring(0, 10),
                "personnel-" + UUID.randomUUID() + "@example.test",
                PersonnelType.PERSONAL_TRAINER,
                PersonnelStatus.ACTIVE,
                null,
                "Strength"));

        assertTrue(created.personnelId() > 0);
        assertEquals(
                created,
                service.findPersonnelById(created.personnelId())
                        .orElseThrow(() -> new AssertionError("Created personnel was not found.")));

        Personnel updated = new Personnel(
                created.personnelId(),
                fullName + " Updated",
                created.phone(),
                created.email(),
                created.personnelType(),
                PersonnelStatus.ON_LEAVE,
                null,
                "Mobility");
        assertEquals(1, service.updatePersonnel(updated));
        assertEquals(
                updated,
                service.findPersonnelById(created.personnelId())
                        .orElseThrow(() -> new AssertionError("Updated personnel was not found.")));

        assertEquals(1, service.deletePersonnel(created.personnelId()));
        assertFalse(service.findPersonnelById(created.personnelId()).isPresent());
    }

    private static PersonnelService serviceForTestDatabase() {
        String databaseUrl = System.getenv("GYM_DB_URL");
        assertTrue(
                databaseUrl != null
                        && databaseUrl.startsWith("jdbc:mysql://127.0.0.1:3306/gym_management_test"),
                "Integration tests may only write to gym_management_test.");
        return new PersonnelService(new JdbcPersonnelRepository(new DatabaseConnection()));
    }
}
