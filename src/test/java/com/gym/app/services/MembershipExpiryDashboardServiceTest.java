package com.gym.app.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gym.app.domain.Member;
import com.gym.app.domain.Membership;
import com.gym.app.models.AlertItemDTO;
import com.gym.app.models.AlertItemDTO.Severity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class MembershipExpiryDashboardServiceTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);
    private static final Member MEMBER = new Member(
            3, "Test Member", "0123456789", null, LocalDateTime.of(2026, 1, 1, 9, 0));

    @Test
    void includesEnabledMembershipsExpiringWithinFourteenDays() {
        Membership expiresToday = membership(1, TODAY, true, TODAY);
        Membership expiresInFourteenDays = membership(2, TODAY.plusDays(14), true, TODAY);
        Membership expiresInFifteenDays = membership(3, TODAY.plusDays(15), true, TODAY);

        List<AlertItemDTO> alerts = MembershipExpiryDashboardService.buildAlerts(
                List.of(MEMBER),
                List.of(expiresInFifteenDays, expiresInFourteenDays, expiresToday),
                TODAY);

        assertEquals(List.of("1", "2"), alerts.stream().map(AlertItemDTO::targetId).toList());
        assertTrue(alerts.stream().allMatch(alert -> alert.severity() == Severity.WARNING));
    }

    @Test
    void includesExpiredEnabledMembershipsAsOverdue() {
        Membership expiredFourteenDaysAgo = membership(1, TODAY.minusDays(14), true, TODAY);
        Membership expiredFifteenDaysAgo = membership(2, TODAY.minusDays(15), true, TODAY);
        Membership disabledExpired = membership(3, TODAY.minusDays(1), false, TODAY);

        List<AlertItemDTO> alerts = MembershipExpiryDashboardService.buildAlerts(
                List.of(MEMBER),
                List.of(expiredFourteenDaysAgo, expiredFifteenDaysAgo, disabledExpired),
                TODAY);

        assertEquals(List.of("2", "1"), alerts.stream().map(AlertItemDTO::targetId).toList());
        assertTrue(alerts.stream().allMatch(alert -> alert.severity() == Severity.OVERDUE));
        assertTrue(alerts.get(1).detailText().contains("expired 14 day(s) ago"));
    }

    private static Membership membership(
            long membershipId, LocalDate endDate, boolean enabled, LocalDate today) {
        return new Membership(
                membershipId,
                MEMBER.memberId(),
                today.minusDays(30),
                endDate,
                BigDecimal.ZERO,
                enabled);
    }
}
