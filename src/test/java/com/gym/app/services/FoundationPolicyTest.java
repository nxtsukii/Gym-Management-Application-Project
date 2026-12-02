package com.gym.app.services;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.gym.app.domain.Attendance;
import com.gym.app.domain.Membership;
import com.gym.app.domain.Payment;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class FoundationPolicyTest {
    private static final LocalDate START = LocalDate.of(2026, 12, 1);
    private static final LocalDate END = LocalDate.of(2026, 12, 31);

    @Test
    void rejectsOverlappingMembershipRanges() {
        Membership existing = membership(BigDecimal.valueOf(100));

        assertThrows(IllegalArgumentException.class,
                () -> MembershipPolicy.validateNoOverlap(
                        1,
                        START.minusDays(1),
                        START,
                        List.of(existing)));
    }

    @Test
    void allowsAdjacentMembershipRanges() {
        Membership existing = membership(BigDecimal.valueOf(100));

        assertDoesNotThrow(() -> MembershipPolicy.validateNoOverlap(
                1,
                END.plusDays(1),
                END.plusDays(31),
                List.of(existing)));
    }

    @Test
    void allowsZeroPaymentForZeroFeeMembership() {
        Membership membership = membership(BigDecimal.ZERO);
        Payment payment = payment(membership.membershipId(), BigDecimal.ZERO);

        assertDoesNotThrow(() -> PaymentPolicy.validatePayment(
                membership,
                payment,
                List.of()));
    }

    @Test
    void rejectsPaymentWithWrongAmountOrDuplicatePayment() {
        Membership membership = membership(BigDecimal.valueOf(100));
        Payment wrongAmount = payment(membership.membershipId(), BigDecimal.ZERO);

        assertThrows(IllegalArgumentException.class,
                () -> PaymentPolicy.validatePayment(
                        membership,
                        wrongAmount,
                        List.of()));

        Payment existing = payment(membership.membershipId(), BigDecimal.valueOf(100));
        Payment replacement = payment(membership.membershipId(), BigDecimal.valueOf(100));
        assertThrows(IllegalStateException.class,
                () -> PaymentPolicy.validatePayment(
                        membership,
                        replacement,
                        List.of(existing)));
    }

    @Test
    void allowsActiveCheckInOncePerMemberPerDay() {
        Membership membership = membership(BigDecimal.ZERO);
        LocalDateTime checkinAt = LocalDateTime.of(2026, 12, 15, 10, 0);

        assertDoesNotThrow(() -> CheckInPolicy.validateCheckIn(
                membership,
                checkinAt,
                List.of(membership),
                List.of()));

        Attendance existing = new Attendance(
                1,
                membership.membershipId(),
                checkinAt);
        assertThrows(IllegalStateException.class,
                () -> CheckInPolicy.validateCheckIn(
                        membership,
                        checkinAt.plusHours(2),
                        List.of(membership),
                        List.of(existing)));
    }

    @Test
    void rejectsInactiveMembershipCheckIn() {
        Membership membership = new Membership(
                1,
                1,
                START,
                END,
                BigDecimal.ZERO,
                false);

        assertThrows(IllegalStateException.class,
                () -> CheckInPolicy.validateCheckIn(
                        membership,
                        LocalDateTime.of(2026, 12, 15, 10, 0),
                        List.of(membership),
                        List.of()));
    }

    private static Membership membership(BigDecimal fee) {
        return new Membership(
                1,
                1,
                START,
                END,
                fee,
                true);
    }

    private static Payment payment(long membershipId, BigDecimal amount) {
        return new Payment(
                1,
                membershipId,
                amount,
                LocalDateTime.of(2026, 12, 1, 9, 0));
    }
}
