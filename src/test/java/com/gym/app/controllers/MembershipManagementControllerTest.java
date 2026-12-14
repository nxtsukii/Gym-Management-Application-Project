package com.gym.app.controllers;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gym.app.models.Membership;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class MembershipManagementControllerTest {
    @Test
    void focusedAlertMembershipMatchesOnlyTheExactMembershipId() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2027, 1, 1);
        Membership target = new Membership(57, 90, start, end, BigDecimal.valueOf(500000), true);
        Membership similarId = new Membership(157, 90, start, end, BigDecimal.valueOf(500000), true);

        assertTrue(MembershipManagementController.matchesFocusedMembership(target, 57));
        assertFalse(MembershipManagementController.matchesFocusedMembership(similarId, 57));
    }
}
