package com.gym.app.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gym.app.database.DatabaseConnection;
import com.gym.app.domain.Member;
import com.gym.app.services.MemberService;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

@EnabledIfSystemProperty(named = "gym.db.integration", matches = "true")
class JdbcMemberRepositoryIntegrationTest {
    @Test
    void createsMemberAndFindsItById() throws SQLException {
        MemberService service = serviceForTestDatabase();
        String uniqueSuffix = UUID.randomUUID().toString();

        Member created = service.createMember(
                "Repository Test " + uniqueSuffix,
                "T" + uniqueSuffix.substring(0, 10),
                "repo-test-" + uniqueSuffix + "@example.test");

        assertTrue(created.memberId() > 0);
        assertEquals("Repository Test " + uniqueSuffix, created.fullName());
        assertEquals(
                created,
                service.findMemberById(created.memberId())
                        .orElseThrow(() -> new AssertionError("Created member was not found.")));
        assertTrue(service.findAllMembers().contains(created));
    }

    @Test
    void searchesMembersByNamePhoneAndEmail() throws SQLException {
        MemberService service = serviceForTestDatabase();
        String fullName = "Repository Search " + UUID.randomUUID();
        String phone = "T" + UUID.randomUUID().toString().substring(0, 10);
        String email = "repo-" + UUID.randomUUID() + "@example.test";
        Member created = service.createMember(fullName, phone, email);

        assertEquals(List.of(created), service.searchMembers(fullName));
        assertEquals(List.of(created), service.searchMembers(phone.substring(1, 7)));
        assertEquals(List.of(created), service.searchMembers(email));
    }

    @Test
    void updatesMemberProfile() throws SQLException {
        MemberService service = serviceForTestDatabase();
        String uniqueSuffix = UUID.randomUUID().toString();
        Member created = service.createMember(
                "Repository Before " + uniqueSuffix,
                "B" + uniqueSuffix.substring(0, 10),
                "before-" + uniqueSuffix + "@example.test");
        Member updated = new Member(
                created.memberId(),
                "Repository After " + uniqueSuffix,
                "A" + uniqueSuffix.substring(0, 10),
                "after-" + uniqueSuffix + "@example.test",
                created.joinedAt());

        assertEquals(1, service.updateMemberProfile(updated));
        assertEquals(
                updated,
                service.findMemberById(created.memberId())
                        .orElseThrow(() -> new AssertionError("Updated member was not found.")));
    }

    private static MemberService serviceForTestDatabase() {
        String databaseUrl = System.getenv("GYM_DB_URL");
        assertNotNull(databaseUrl, "GYM_DB_URL must target the test database.");
        assertTrue(
                databaseUrl.startsWith("jdbc:mysql://127.0.0.1:3306/gym_management_test"),
                "Integration tests may only write to gym_management_test.");
        return new MemberService(new JdbcMemberRepository(new DatabaseConnection()));
    }
}
