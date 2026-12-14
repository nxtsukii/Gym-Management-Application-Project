package com.gym.app.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gym.app.database.DatabaseConnection;
import com.gym.app.domain.Attendance;
import com.gym.app.domain.Member;
import com.gym.app.domain.Membership;
import com.gym.app.services.CheckInService;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

@EnabledIfSystemProperty(named = "gym.db.integration", matches = "true")
class JdbcAttendanceRepositoryIntegrationTest {
    @Test
    void allowsOneCheckInPerDayAndAnotherOnTheNextDay() throws SQLException {
        LocalDate today = LocalDate.now();
        Membership membership = createMembership(today.minusDays(1), today.plusDays(2));
        AttendanceRepository repository = repositoryForTestDatabase();
        CheckInService service = new CheckInService(repository);

        Attendance first = service.checkIn(membership.membershipId());
        LocalDate firstDate = first.checkinAt().toLocalDate();

        assertEquals(membership.membershipId(), first.membershipId());
        assertTrue(!firstDate.isBefore(today) && !firstDate.isAfter(today.plusDays(1)));
        assertThrows(
                IllegalStateException.class,
                () -> repository.checkIn(membership.membershipId(), firstDate.atTime(10, 0)));

        LocalDate nextDate = firstDate.plusDays(1);
        Attendance nextDay = repository.checkIn(
                membership.membershipId(), nextDate.atTime(9, 0));

        assertEquals(nextDate.atTime(9, 0), nextDay.checkinAt());
        assertEquals(2, countAttendance(membership.membershipId()));
        assertEquals(first.checkinAt(), findCheckIn(first.attendanceId()));
        assertTrue(new CheckInService(repository).findAllCheckIns().contains(first));
    }

    @Test
    void rejectsCheckInForMembershipThatIsNotActiveYet() throws SQLException {
        LocalDate today = LocalDate.now();
        Membership membership = createMembership(today.plusDays(1), today.plusDays(30));
        AttendanceRepository repository = repositoryForTestDatabase();

        assertThrows(
                IllegalStateException.class,
                () -> repository.checkIn(
                        membership.membershipId(), today.atTime(9, 0)));

        assertEquals(0, countAttendance(membership.membershipId()));
    }

    private static Membership createMembership(LocalDate startDate, LocalDate endDate)
            throws SQLException {
        String databaseUrl = System.getenv("GYM_DB_URL");
        assertNotNull(databaseUrl, "GYM_DB_URL must target the test database.");
        assertTrue(
                databaseUrl.startsWith("jdbc:mysql://127.0.0.1:3306/gym_management_test"),
                "Integration tests may only write to gym_management_test.");

        String uniqueSuffix = UUID.randomUUID().toString();
        Member member = new JdbcMemberRepository(new DatabaseConnection()).create(
                "Attendance Repository Test " + uniqueSuffix,
                "A" + uniqueSuffix.substring(0, 10),
                "attendance-test-" + uniqueSuffix + "@example.test");
        return new JdbcMembershipRepository(new DatabaseConnection()).createWithPayment(
                member.memberId(), startDate, endDate, BigDecimal.valueOf(250));
    }

    private static JdbcAttendanceRepository repositoryForTestDatabase() {
        String databaseUrl = System.getenv("GYM_DB_URL");
        assertNotNull(databaseUrl, "GYM_DB_URL must target the test database.");
        assertTrue(
                databaseUrl.startsWith("jdbc:mysql://127.0.0.1:3306/gym_management_test"),
                "Integration tests may only write to gym_management_test.");
        return new JdbcAttendanceRepository(new DatabaseConnection());
    }

    private static int countAttendance(long membershipId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM attendance WHERE membership_id = ?";
        try (Connection connection = new DatabaseConnection().getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, membershipId);
            try (ResultSet results = statement.executeQuery()) {
                results.next();
                return results.getInt(1);
            }
        }
    }

    private static LocalDateTime findCheckIn(long attendanceId) throws SQLException {
        String sql = "SELECT checkin_at FROM attendance WHERE attendance_id = ?";
        try (Connection connection = new DatabaseConnection().getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, attendanceId);
            try (ResultSet results = statement.executeQuery()) {
                assertTrue(results.next(), "Check-in was not persisted.");
                return results.getTimestamp("checkin_at").toLocalDateTime();
            }
        }
    }
}
