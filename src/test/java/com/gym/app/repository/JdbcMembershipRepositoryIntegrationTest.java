package com.gym.app.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gym.app.database.DatabaseConnection;
import com.gym.app.domain.Membership;
import com.gym.app.domain.Member;
import com.gym.app.services.MembershipService;
import com.gym.app.services.PaymentService;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

@EnabledIfSystemProperty(named = "gym.db.integration", matches = "true")
class JdbcMembershipRepositoryIntegrationTest {
    private static final LocalDate START_DATE = LocalDate.of(2026, 12, 1);
    private static final LocalDate END_DATE = LocalDate.of(2026, 12, 31);

    @Test
    void createsMembershipAndMatchingPaymentTogether() throws SQLException {
        long memberId = createTestMember();
        BigDecimal fee = new BigDecimal("250");

        Membership membership = serviceForTestDatabase().createMembershipWithPayment(
                memberId, START_DATE, END_DATE, fee);

        assertEquals(memberId, membership.memberId());
        assertEquals(fee, membership.fee());
        assertTrue(membership.enabled());
        assertPayment(membership.membershipId(), fee);

        PaymentService paymentService = new PaymentService(
                new JdbcPaymentRepository(new DatabaseConnection()));
        assertEquals(fee, paymentService.findByMembershipId(membership.membershipId())
                .orElseThrow(() -> new AssertionError("Created payment was not found."))
                .amount());
        assertTrue(paymentService.findAllPayments().stream()
                .anyMatch(payment -> payment.membershipId() == membership.membershipId()));
    }

    @Test
    void createsZeroFeeMembershipWithZeroPayment() throws SQLException {
        long memberId = createTestMember();

        Membership membership = serviceForTestDatabase().createMembershipWithPayment(
                memberId, START_DATE, END_DATE, BigDecimal.ZERO);

        assertPayment(membership.membershipId(), BigDecimal.ZERO);
    }

    @Test
    void listsMembershipsAndPersistsEnabledState() throws SQLException {
        long memberId = createTestMember();
        MembershipService service = serviceForTestDatabase();
        Membership membership = service.createMembershipWithPayment(
                memberId, START_DATE, END_DATE, BigDecimal.valueOf(250));

        service.setMembershipEnabled(membership.membershipId(), false);

        assertTrue(service.findAllMemberships().stream()
                .anyMatch(found -> found.membershipId() == membership.membershipId()
                        && !found.enabled()));
    }

    @Test
    void rejectsOverlappingMembershipWithoutCreatingAnotherPayment() throws SQLException {
        long memberId = createTestMember();
        MembershipService service = serviceForTestDatabase();
        Membership original = service.createMembershipWithPayment(
                memberId, START_DATE, END_DATE, BigDecimal.valueOf(250));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createMembershipWithPayment(
                        memberId,
                        END_DATE,
                        END_DATE.plusDays(30),
                        BigDecimal.valueOf(250)));

        assertEquals(1, countMemberships(memberId));
        assertEquals(1, countPayments(memberId));
        assertPayment(original.membershipId(), BigDecimal.valueOf(250));
    }

    private static long createTestMember() throws SQLException {
        assertTestDatabase();
        String uniqueSuffix = UUID.randomUUID().toString();
        Member member = new JdbcMemberRepository(new DatabaseConnection()).create(
                "Membership Repository Test " + uniqueSuffix,
                "M" + uniqueSuffix.substring(0, 10),
                "membership-test-" + uniqueSuffix + "@example.test");
        return member.memberId();
    }

    private static MembershipService serviceForTestDatabase() {
        assertTestDatabase();
        return new MembershipService(new JdbcMembershipRepository(new DatabaseConnection()));
    }

    private static void assertTestDatabase() {
        String databaseUrl = System.getenv("GYM_DB_URL");
        assertNotNull(databaseUrl, "GYM_DB_URL must target the test database.");
        assertTrue(
                databaseUrl.startsWith("jdbc:mysql://127.0.0.1:3306/gym_management_test"),
                "Integration tests may only write to gym_management_test.");
    }

    private static void assertPayment(long membershipId, BigDecimal expectedAmount)
            throws SQLException {
        String sql = "SELECT amount FROM payments WHERE membership_id = ?";
        try (Connection connection = new DatabaseConnection().getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, membershipId);
            try (ResultSet results = statement.executeQuery()) {
                assertTrue(results.next(), "Membership payment was not created.");
                assertEquals(0, expectedAmount.compareTo(results.getBigDecimal("amount")));
                assertFalse(results.next(), "Membership must have only one payment.");
            }
        }
    }

    private static int countMemberships(long memberId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM memberships WHERE member_id = ?";
        try (Connection connection = new DatabaseConnection().getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, memberId);
            try (ResultSet results = statement.executeQuery()) {
                results.next();
                return results.getInt(1);
            }
        }
    }

    private static int countPayments(long memberId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM payments p"
                + " JOIN memberships m ON m.membership_id = p.membership_id"
                + " WHERE m.member_id = ?";
        try (Connection connection = new DatabaseConnection().getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, memberId);
            try (ResultSet results = statement.executeQuery()) {
                results.next();
                return results.getInt(1);
            }
        }
    }
}
